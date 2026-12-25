#!/usr/bin/env python3
"""Headless NRO TCP smoke test client matching src/network/MessageSendCollect.java.

Protocol fidelity verified against:
  - src/network/MessageSendCollect.java (XOR curR/curW, 2B BE / 3B LE-minus-128)
  - src/network/KeyHandler.java (cmd -27 session key handshake)
  - src/server/Controller.java & src/server/ServerManager.java (cmd 120 sub 1-3)

Pure Python 3.12 stdlib. Windows PowerShell 5.1 safe.
Exit codes:
  0 = PASS (self-test or live smoke test succeeded)
  1 = FAIL (test assertion failed or TCP smoke test failed)
  2 = Usage error
"""
from __future__ import annotations

import argparse
import io
import socket
import struct
import sys
import threading
from dataclasses import dataclass
from typing import Iterable

# Exact S->C 3-byte extended length commands from MessageSendCollect.java:70
EXTENDED_3BYTE_CMDS = frozenset({-32, -66, -74, 11, -67, -87, 66})
MAX_STANDARD_PACKET_BYTES = 16384  # AntiDdosGuard default


def to_sbyte(val: int) -> int:
    val &= 0xFF
    return val - 256 if val >= 128 else val


class DataWriter:
    """Big-endian Java DataOutputStream subset."""

    def __init__(self) -> None:
        self._buf = bytearray()

    def write_byte(self, val: int) -> None:
        self._buf.append(val & 0xFF)

    def write_bool(self, val: bool) -> None:
        self._buf.append(1 if val else 0)

    def write_short(self, val: int) -> None:
        self._buf.extend(struct.pack(">h", val))

    def write_unsigned_short(self, val: int) -> None:
        self._buf.extend(struct.pack(">H", val))

    def write_int(self, val: int) -> None:
        self._buf.extend(struct.pack(">i", val))

    def write_utf(self, text: str) -> None:
        enc = text.encode("utf-8")
        if len(enc) > 65535:
            raise ValueError(f"UTF string too long: {len(enc)} bytes")
        self.write_unsigned_short(len(enc))
        self._buf.extend(enc)

    def to_bytes(self) -> bytes:
        return bytes(self._buf)


class DataReader:
    """Big-endian Java DataInputStream subset."""

    def __init__(self, data: bytes) -> None:
        self._bio = io.BytesIO(data)
        self._total = len(data)

    def available(self) -> int:
        return max(0, self._total - self._bio.tell())

    def _read_exact(self, n: int) -> bytes:
        b = self._bio.read(n)
        if len(b) != n:
            raise EOFError(f"Expected {n} bytes, got {len(b)}")
        return b

    def read_byte(self) -> int:
        return struct.unpack(">b", self._read_exact(1))[0]

    def read_unsigned_byte(self) -> int:
        return self._read_exact(1)[0]

    def read_bool(self) -> bool:
        return self.read_unsigned_byte() != 0

    def read_short(self) -> int:
        return struct.unpack(">h", self._read_exact(2))[0]

    def read_unsigned_short(self) -> int:
        return struct.unpack(">H", self._read_exact(2))[0]

    def read_int(self) -> int:
        return struct.unpack(">i", self._read_exact(4))[0]

    def read_utf(self) -> str:
        length = self.read_unsigned_short()
        return self._read_exact(length).decode("utf-8")


@dataclass(frozen=True)
class NroMessage:
    cmd: int  # signed byte -128..127
    data: bytes


class SessionCipher:
    """Mirrors MessageSendCollect.curR / curW rolling XOR state."""

    def __init__(self, key: bytes = b"") -> None:
        self.key: bytes = key
        self.sent_key: bool = False
        self.cur_r: int = 0
        self.cur_w: int = 0

    def set_key(self, key: bytes) -> None:
        if not key:
            raise ValueError("Session key must be non-empty")
        self.key = key
        self.cur_r = 0
        self.cur_w = 0
        self.sent_key = True

    def read_key(self, b: int) -> int:
        out = (self.key[self.cur_r] ^ (b & 0xFF)) & 0xFF
        self.cur_r = (self.cur_r + 1) % len(self.key)
        return out

    def write_key(self, b: int) -> int:
        out = (self.key[self.cur_w] ^ (b & 0xFF)) & 0xFF
        self.cur_w = (self.cur_w + 1) % len(self.key)
        return out


def encode_packet(cipher: SessionCipher, msg: NroMessage, *, allow_3byte: bool = True) -> bytes:
    """Encode an NRO packet matching MessageSendCollect.doSendMessage()."""
    cmd = to_sbyte(msg.cmd)
    out = bytearray()
    if cipher.sent_key:
        out.append(cipher.write_key(cmd & 0xFF))
    else:
        out.append(cmd & 0xFF)

    data = msg.data
    size = len(data)
    if allow_3byte and cmd in EXTENDED_3BYTE_CMDS:
        # MessageSendCollect.java:70-76: LE 24-bit, XORed then minus 128 (mod 256)
        b2 = cipher.write_key(size & 0xFF)
        out.append((b2 - 128) & 0xFF)
        b3 = cipher.write_key((size >> 8) & 0xFF)
        out.append((b3 - 128) & 0xFF)
        b4 = cipher.write_key((size >> 16) & 0xFF)
        out.append((b4 - 128) & 0xFF)
    elif cipher.sent_key:
        out.append(cipher.write_key((size >> 8) & 0xFF))
        out.append(cipher.write_key(size & 0xFF))
    else:
        out.extend(struct.pack(">H", size))

    if cipher.sent_key:
        for b in data:
            out.append(cipher.write_key(b))
    else:
        out.extend(data)
    return bytes(out)


def _recv_exact(sock: socket.socket, n: int) -> bytes:
    buf = bytearray()
    while len(buf) < n:
        chunk = sock.recv(n - len(buf))
        if not chunk:
            raise EOFError(f"Unexpected EOF: needed {n}, got {len(buf)}")
        buf.extend(chunk)
    return bytes(buf)


def decode_packet_from_reader(
    cipher: SessionCipher,
    read_bytes,
    *,
    allow_3byte: bool = True,
    max_standard_bytes: int = MAX_STANDARD_PACKET_BYTES,
) -> NroMessage:
    """Decode an NRO packet using a callable read_bytes(n) -> bytes."""
    raw_cmd = read_bytes(1)[0]
    cmd = to_sbyte(cipher.read_key(raw_cmd) if cipher.sent_key else raw_cmd)

    if allow_3byte and cmd in EXTENDED_3BYTE_CMDS:
        raw3 = read_bytes(3)
        b0 = cipher.read_key((raw3[0] + 128) & 0xFF)
        b1 = cipher.read_key((raw3[1] + 128) & 0xFF)
        b2 = cipher.read_key((raw3[2] + 128) & 0xFF)
        size = b0 | (b1 << 8) | (b2 << 16)
    elif cipher.sent_key:
        raw2 = read_bytes(2)
        hi = cipher.read_key(raw2[0])
        lo = cipher.read_key(raw2[1])
        size = (hi << 8) | lo
        if size > max_standard_bytes:
            raise ValueError(f"Packet too large: {size}B (cmd={cmd}, max={max_standard_bytes})")
    else:
        size = struct.unpack(">H", read_bytes(2))[0]
        if size > max_standard_bytes:
            raise ValueError(f"Packet too large: {size}B (cmd={cmd}, max={max_standard_bytes})")

    payload = read_bytes(size) if size > 0 else b""
    if cipher.sent_key and size > 0:
        payload = bytes(cipher.read_key(b) for b in payload)
    return NroMessage(cmd=cmd, data=payload)


def decode_packet_bytes(
    cipher: SessionCipher,
    wire: bytes,
    *,
    allow_3byte: bool = True,
    max_standard_bytes: int = MAX_STANDARD_PACKET_BYTES,
) -> NroMessage:
    bio = io.BytesIO(wire)

    def _r(n: int) -> bytes:
        b = bio.read(n)
        if len(b) != n:
            raise EOFError(f"Truncated wire frame: need {n}, got {len(b)}")
        return b

    msg = decode_packet_from_reader(
        cipher, _r, allow_3byte=allow_3byte, max_standard_bytes=max_standard_bytes
    )
    if bio.tell() != len(wire):
        raise ValueError(f"Trailing bytes after packet: {len(wire) - bio.tell()}")
    return msg


# ---- Protocol encoders / decoders: cmd -27 & cmd 120 sub 1-3 ----

def encode_session_key_request() -> NroMessage:
    return NroMessage(cmd=-27, data=b"")


def encode_session_key_response(key: bytes) -> NroMessage:
    if not key:
        raise ValueError("key must be non-empty")
    w = DataWriter()
    w.write_byte(len(key))
    w.write_byte(key[0])
    for i in range(1, len(key)):
        w.write_byte(key[i] ^ key[i - 1])
    return NroMessage(cmd=-27, data=w.to_bytes())


def decode_session_key_response(msg: NroMessage) -> bytes:
    if msg.cmd != -27:
        raise ValueError(f"Expected cmd -27, got {msg.cmd}")
    r = DataReader(msg.data)
    klen = r.read_unsigned_byte()
    if klen == 0:
        raise ValueError("Server returned 0-length session key")
    key = bytearray(klen)
    key[0] = r.read_unsigned_byte()
    for i in range(1, klen):
        key[i] = key[i - 1] ^ r.read_unsigned_byte()
    return bytes(key)


def encode_cmd120_sub1_req(cap_bits: int | None = None) -> NroMessage:
    w = DataWriter()
    w.write_byte(1)
    if cap_bits is not None:
        w.write_int(cap_bits)
    return NroMessage(cmd=120, data=w.to_bytes())


def decode_cmd120_sub1_resp(msg: NroMessage) -> dict[str, object]:
    if msg.cmd != 120:
        raise ValueError(f"Expected cmd 120, got {msg.cmd}")
    r = DataReader(msg.data)
    sub = r.read_byte()
    if sub != 1:
        raise ValueError(f"Expected sub 1, got {sub}")
    return {"sub": sub, "link_web": r.read_utf(), "is_admin": r.read_bool()}


def encode_cmd120_sub1_resp(link_web: str, is_admin: bool) -> NroMessage:
    w = DataWriter()
    w.write_byte(1)
    w.write_utf(link_web)
    w.write_bool(is_admin)
    return NroMessage(cmd=120, data=w.to_bytes())


def encode_cmd120_sub2_req(new_url: str) -> NroMessage:
    w = DataWriter()
    w.write_byte(2)
    w.write_utf(new_url)
    return NroMessage(cmd=120, data=w.to_bytes())


def decode_cmd120_sub2_req(msg: NroMessage) -> dict[str, object]:
    if msg.cmd != 120:
        raise ValueError(f"Expected cmd 120, got {msg.cmd}")
    r = DataReader(msg.data)
    sub = r.read_byte()
    if sub != 2:
        raise ValueError(f"Expected sub 2, got {sub}")
    return {"sub": sub, "new_url": r.read_utf()}


def encode_cmd120_sub3_req() -> NroMessage:
    w = DataWriter()
    w.write_byte(3)
    return NroMessage(cmd=120, data=w.to_bytes())


def encode_cmd120_sub3_resp(bosses: Iterable[tuple[str, str, int, int]]) -> NroMessage:
    rows = list(bosses)[:100]
    w = DataWriter()
    w.write_byte(3)
    w.write_short(len(rows))
    for boss_name, map_name, map_id, zone_id in rows:
        w.write_utf(boss_name)
        w.write_utf(map_name)
        w.write_short(map_id)
        w.write_byte(zone_id)
    return NroMessage(cmd=120, data=w.to_bytes())


def decode_cmd120_sub3_resp(msg: NroMessage) -> dict[str, object]:
    if msg.cmd != 120:
        raise ValueError(f"Expected cmd 120, got {msg.cmd}")
    r = DataReader(msg.data)
    sub = r.read_byte()
    if sub != 3:
        raise ValueError(f"Expected sub 3, got {sub}")
    count = r.read_short()
    bosses = []
    for _ in range(count):
        bosses.append({
            "boss_name": r.read_utf(),
            "map_name": r.read_utf(),
            "map_id": r.read_short(),
            "zone_id": r.read_byte(),
        })
    return {"sub": sub, "count": count, "bosses": bosses}


# ---- Live smoke test ----

def run_live_smoke_test(
    host: str,
    port: int,
    timeout: float = 5.0,
    cap_bits: int | None = None,
    check_bosses: bool = True,
) -> int:
    cipher = SessionCipher()
    try:
        with socket.create_connection((host, port), timeout=timeout) as sock:
            sock.settimeout(timeout)
            # 1. Send -27 handshake request
            sock.sendall(encode_packet(cipher, encode_session_key_request(), allow_3byte=False))
            key_msg = decode_packet_from_reader(cipher, lambda n: _recv_exact(sock, n), allow_3byte=True)
            session_key = decode_session_key_response(key_msg)
            cipher.set_key(session_key)
            print(f"[PASS] -27 handshake OK (key_len={len(session_key)})")

            # 2. Send cmd 120 sub 1
            sock.sendall(encode_packet(cipher, encode_cmd120_sub1_req(cap_bits), allow_3byte=False))
            sub1_msg = decode_packet_from_reader(cipher, lambda n: _recv_exact(sock, n), allow_3byte=True)
            sub1 = decode_cmd120_sub1_resp(sub1_msg)
            print(f"[PASS] cmd 120 sub 1 OK: link_web={sub1['link_web']} is_admin={sub1['is_admin']}")

            # 3. Optional cmd 120 sub 3
            if check_bosses:
                sock.sendall(encode_packet(cipher, encode_cmd120_sub3_req(), allow_3byte=False))
                sub3_msg = decode_packet_from_reader(cipher, lambda n: _recv_exact(sock, n), allow_3byte=True)
                sub3 = decode_cmd120_sub3_resp(sub3_msg)
                print(f"[PASS] cmd 120 sub 3 OK: active_bosses={sub3['count']}")
        return 0
    except Exception as exc:
        print(f"[FAIL] Live TCP smoke test {host}:{port} failed: {type(exc).__name__}: {exc}", file=sys.stderr)
        return 1


# ---- Offline self-test suite ----

def _mock_server_thread(srv: socket.socket, key: bytes, errors: list[str]) -> None:
    try:
        conn, _ = srv.accept()
        with conn:
            conn.settimeout(3.0)
            sc = SessionCipher()
            # Expect -27 request
            req0 = decode_packet_from_reader(sc, lambda n: _recv_exact(conn, n), allow_3byte=False)
            assert req0.cmd == -27, f"mock expected -27, got {req0.cmd}"
            conn.sendall(encode_packet(sc, encode_session_key_response(key), allow_3byte=False))
            sc.set_key(key)

            # Expect cmd 120 sub 1
            req1 = decode_packet_from_reader(sc, lambda n: _recv_exact(conn, n), allow_3byte=False)
            assert req1.cmd == 120 and req1.data[0] == 1
            conn.sendall(encode_packet(sc, encode_cmd120_sub1_resp("https://example.local", False)))

            # Expect cmd 120 sub 3
            req3 = decode_packet_from_reader(sc, lambda n: _recv_exact(conn, n), allow_3byte=False)
            assert req3.cmd == 120 and req3.data[0] == 3
            conn.sendall(encode_packet(sc, encode_cmd120_sub3_resp([
                ("Fide Đại Đế", "Địa Ngục Dung Nham", 195, -1),
                ("Rồng Băng", "Vực Băng", 197, -1),
            ])))
    except Exception as exc:
        errors.append(f"{type(exc).__name__}: {exc}")


def run_self_test() -> int:
    passed = 0

    def check(name: str, fn) -> None:
        nonlocal passed
        fn()
        passed += 1
        print(f"[PASS] {name}")

    # 1. Rolling XOR key round-trip (single-byte, 3-byte, 7-byte, wrap-around)
    def t_xor() -> None:
        for key in (b"\x00", b"NRO", b"A7xK9pQ"):
            tx, rx = SessionCipher(), SessionCipher()
            tx.set_key(key)
            rx.set_key(key)
            for idx in range(5):
                payload = bytes((i * 13 + idx) & 0xFF for i in range(40 + idx * 7))
                msg = NroMessage(cmd=120, data=payload)
                wire = encode_packet(tx, msg)
                got = decode_packet_bytes(rx, wire)
                assert got == msg, f"XOR mismatch for key={key!r} pkt={idx}"

    # 2. 2-byte standard framing (pre-key & post-key, empty & 4096B)
    def t_2byte() -> None:
        tx0, rx0 = SessionCipher(), SessionCipher()
        for sz in (0, 1, 255, 4096):
            msg = NroMessage(cmd=120, data=bytes([sz & 0xFF]) * sz)
            wire = encode_packet(tx0, msg)
            assert len(wire) == 3 + sz
            assert decode_packet_bytes(rx0, wire) == msg
        tx1, rx1 = SessionCipher(), SessionCipher()
        tx1.set_key(b"NROBEAR")
        rx1.set_key(b"NROBEAR")
        for sz in (0, 1, 300, 16384):
            msg = NroMessage(cmd=-42, data=b"Z" * sz)
            wire = encode_packet(tx1, msg)
            assert len(wire) == 3 + sz
            assert decode_packet_bytes(rx1, wire) == msg

    # 3. 3-byte extended length framing for ALL 7 commands (including >65535B)
    def t_3byte() -> None:
        for cmd in sorted(EXTENDED_3BYTE_CMDS):
            tx, rx = SessionCipher(), SessionCipher()
            tx.set_key(b"K3EXT77")
            rx.set_key(b"K3EXT77")
            size = 70000 if cmd == -67 else 512
            payload = bytes((i * 31 + (cmd & 0xFF)) & 0xFF for i in range(size))
            msg = NroMessage(cmd=cmd, data=payload)
            wire = encode_packet(tx, msg)
            assert len(wire) == 4 + size, f"Expected 4-byte header for cmd={cmd}"
            got = decode_packet_bytes(rx, wire)
            assert got == msg, f"3-byte frame mismatch for cmd={cmd}"

    # 4. cmd -27 handshake key encoder/decoder
    def t_cmd_neg27() -> None:
        for key in (b"\x00", b"NRO", b"z9!P2mQ"):
            resp = encode_session_key_response(key)
            decoded = decode_session_key_response(resp)
            assert decoded == key, f"-27 mismatch: {decoded!r} != {key!r}"

    # 5. cmd 120 sub 1 (legacy & capBits), sub 2, sub 3 round-trips
    def t_cmd120() -> None:
        # sub 1 legacy C->S
        m1_legacy = encode_cmd120_sub1_req(None)
        assert m1_legacy.cmd == 120 and m1_legacy.data == b"\x01"
        # sub 1 extended C->S with capBits
        m1_ext = encode_cmd120_sub1_req(0x0F)
        assert len(m1_ext.data) == 5 and DataReader(m1_ext.data).read_byte() == 1
        # sub 1 S->C
        r1 = decode_cmd120_sub1_resp(encode_cmd120_sub1_resp("https://trathutuoitho.online", True))
        assert r1 == {"sub": 1, "link_web": "https://trathutuoitho.online", "is_admin": True}
        # sub 2 C->S
        r2 = decode_cmd120_sub2_req(encode_cmd120_sub2_req("https://nro.example/tin-tuc"))
        assert r2 == {"sub": 2, "new_url": "https://nro.example/tin-tuc"}
        # sub 3 C->S
        m3_req = encode_cmd120_sub3_req()
        assert m3_req.cmd == 120 and m3_req.data == b"\x03"
        # sub 3 S->C
        sample_bosses = [
            ("Broly Huyền Thoại", "Rừng Núi Đỏ", 193, 3),
            ("Boss Địa Ngục", "Địa Ngục Dung Nham", 195, -1),
        ]
        r3 = decode_cmd120_sub3_resp(encode_cmd120_sub3_resp(sample_bosses))
        assert r3["count"] == 2
        assert r3["bosses"][0]["map_id"] == 193 and r3["bosses"][0]["zone_id"] == 3
        assert r3["bosses"][1]["boss_name"] == "Boss Địa Ngục" and r3["bosses"][1]["zone_id"] == -1

    # 6. Oversize standard packet guard
    def t_oversize_guard() -> None:
        tx, rx = SessionCipher(), SessionCipher()
        tx.set_key(b"GUARD12")
        rx.set_key(b"GUARD12")
        wire = encode_packet(tx, NroMessage(cmd=120, data=b"X" * (MAX_STANDARD_PACKET_BYTES + 1)))
        try:
            decode_packet_bytes(rx, wire)
            raise AssertionError("Oversize guard failed to reject packet")
        except ValueError as exc:
            assert "Packet too large" in str(exc)

    # 7. Real loopback TCP end-to-end handshake (-27 -> 120 sub 1 -> 120 sub 3)
    def t_loopback_tcp() -> None:
        errors: list[str] = []
        with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as srv:
            srv.bind(("127.0.0.1", 0))
            srv.listen(1)
            port = srv.getsockname()[1]
            th = threading.Thread(target=_mock_server_thread, args=(srv, b"NRO2026", errors), daemon=True)
            th.start()
            rc = run_live_smoke_test("127.0.0.1", port, timeout=3.0, cap_bits=0x0F, check_bosses=True)
            th.join(timeout=3.0)
            assert rc == 0, f"Loopback smoke test returned {rc}"
            assert not errors, f"Mock server errors: {errors}"

    try:
        check("xor_rolling_cipher_roundtrip", t_xor)
        check("frame_2byte_pre_and_post_key", t_2byte)
        check("frame_3byte_all_7_extended_cmds", t_3byte)
        check("cmd_neg27_handshake_codec", t_cmd_neg27)
        check("cmd_120_sub_1_2_3_codec", t_cmd120)
        check("oversize_packet_guard_16384", t_oversize_guard)
        check("loopback_tcp_e2e_handshake", t_loopback_tcp)
    except AssertionError as exc:
        print(f"[FAIL] Self-test assertion failed: {exc}", file=sys.stderr)
        return 1

    print(f"=== TCP SMOKE CLIENT SELF-TEST: {passed}/{passed} PASSED | EXIT=0 ===")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Headless NRO TCP smoke test client (MessageSendCollect.java exact framing)."
    )
    parser.add_argument("--self-test", action="store_true", help="Run offline codec & loopback TCP self-tests")
    parser.add_argument("--host", default="127.0.0.1", help="Target server host")
    parser.add_argument("--port", type=int, default=14445, help="Target server TCP port")
    parser.add_argument("--timeout", type=float, default=5.0, help="Socket timeout in seconds")
    parser.add_argument("--cap-bits", type=int, default=None, help="Optional cmd 120 sub 1 capBits int")
    parser.add_argument("--no-bosses", action="store_true", help="Skip cmd 120 sub 3 query")
    args = parser.parse_args()

    if args.self_test:
        return run_self_test()
    if args.port < 1 or args.port > 65535:
        print(f"ERROR: invalid --port {args.port}", file=sys.stderr)
        return 2
    return run_live_smoke_test(
        args.host, args.port, timeout=args.timeout, cap_bits=args.cap_bits, check_bosses=not args.no_bosses
    )


if __name__ == "__main__":
    raise SystemExit(main())
