package services;

import consts.ConstPlayer;
import player.NewPet;
import player.Pet;
import player.Player;
import map.service.ChangeMapService;
import utils.SkillUtil;
import utils.Util;

/**
 *
 * @author By beardev
 *
 */
public class PetService {

    private static PetService instance;

    public static PetService gI() {
        if (instance == null) {
            instance = new PetService();
        }
        return instance;
    }

    private void spawnPetSafe(Player player, boolean isMabu, boolean isUub, boolean isKidBeer,
            boolean isJiren, boolean isBlack, boolean hasGender, int gender,
            byte[] limitPower, long startPower, boolean boostLimitForPower, String greeting) {
        if (player == null) {
            return;
        }
        final Pet created;
        synchronized (player) {
            if (player.getSession() == null || server.Client.gI().getPlayer(player.id) != player) {
                return;
            }
            if (hasGender) {
                createNewPet(player, isMabu, isUub, isKidBeer, isJiren, isBlack, (byte) gender);
            } else {
                createNewPet(player, isMabu, isUub, isKidBeer, isJiren, isBlack);
            }
            created = player.pet;
            if (created != null) {
                if (limitPower != null && limitPower.length == 1) {
                    byte lp = limitPower[0];
                    if (boostLimitForPower && startPower >= 50_000_000_000L && lp < 5) {
                        lp = 5;
                    }
                    created.nPoint.limitPower = lp;
                }
                if (startPower > 0) {
                    created.nPoint.power = startPower;
                    created.nPoint.tiemNang = startPower;
                }
                created.nPoint.setBasePoint();
                created.nPoint.setFullHpMp();
            }
        }
        if (created == null) {
            return;
        }
        Thread t = new Thread(() -> {
            try {
                Thread.sleep(1000);
                if (player.getSession() != null && player.pet == created) {
                    Service.gI().chatJustForMe(player, created, greeting);
                }
            } catch (Exception e) {
            }
        }, "Pet-Greeting");
        t.setDaemon(true);
        t.start();
    }

    public void createNormalPet(Player player, int gender, byte... limitPower) {
        spawnPetSafe(player, false, false, false, false, false, true, gender, limitPower, 0L, false,
                "Xin hãy thu nhận tao làm đệ tử");
    }

    public void createNormalPet(Player player, byte... limitPower) {
        spawnPetSafe(player, false, false, false, false, false, false, 0, limitPower, 0L, false,
                "Xin hãy thu nhận tao làm đệ tử");
    }

    public void createMabuPet(Player player, int gender, byte... limitPower) {
        spawnPetSafe(player, true, false, false, false, false, true, gender, limitPower, 0L, false,
                "Oa oa oa...");
    }

    public void createMabuPet(Player player, byte... limitPower) {
        spawnPetSafe(player, true, false, false, false, false, false, 0, limitPower, 0L, false,
                "Oa oa oa...");
    }

    public void createUubPet(Player player, int gender, byte... limitPower) {
        spawnPetSafe(player, false, true, false, false, false, true, gender, limitPower, 0L, false,
                "Xin hãy thu nhận tao làm đệ tử");
    }

    public void createUubPet(Player player, byte... limitPower) {
        if (player == null) {
            return;
        }
        spawnPetSafe(player, false, true, false, false, false, true, player.gender, limitPower, 0L, false,
                "Xin hãy thu nhận tao làm đệ tử");
    }

    public void createJirenPet(Player player, int gender, byte... limitPower) {
        spawnPetSafe(player, false, false, false, true, false, true, gender, limitPower, 0L, false,
                "Xin hãy thu nhận tao làm đệ tử");
    }

    public void createJirenPet(Player player, byte... limitPower) {
        if (player == null) {
            return;
        }
        spawnPetSafe(player, false, false, false, true, false, true, player.gender, limitPower, 0L, false,
                "Xin hãy thu nhận tao làm đệ tử");
    }

    public void createKidBeerPet(Player player, int gender, byte... limitPower) {
        spawnPetSafe(player, false, false, true, false, false, true, gender, limitPower, 0L, false,
                "Hãy hợp tác với ta, Kakarot!");
    }

    public void createKidBeerPet(Player player, byte... limitPower) {
        if (player == null) {
            return;
        }
        spawnPetSafe(player, false, false, true, false, false, true, player.gender, limitPower, 0L, false,
                "Hãy hợp tác với ta, Kakarot!");
    }

    public void createBlackPet(Player player, int gender, byte... limitPower) {
        spawnPetSafe(player, false, false, false, false, true, true, gender, limitPower, 0L, false,
                "Hãy chiêm ngưỡng vẻ đẹp hoàn hảo của ta!");
    }

    public void createBlackPet(Player player, byte... limitPower) {
        if (player == null) {
            return;
        }
        spawnPetSafe(player, false, false, false, false, true, true, player.gender, limitPower, 0L, false,
                "Hãy chiêm ngưỡng vẻ đẹp hoàn hảo của ta!");
    }

    public void changeNormalPet(Player player, int gender) {
        if (player == null || player.pet == null) {
            return;
        }
        byte limitPower = player.pet.nPoint.limitPower;
        if (player.fusion.typeFusion != ConstPlayer.NON_FUSION) {
            player.pet.unFusion();
        }
        ChangeMapService.gI().exitMap(player.pet);
        player.pet.dispose();
        player.pet = null;
        createNormalPet(player, gender, limitPower);
    }

    public void changeNormalPet(Player player) {
        if (player == null || player.pet == null) {
            return;
        }
        byte limitPower = player.pet.nPoint.limitPower;
        if (player.fusion.typeFusion != ConstPlayer.NON_FUSION) {
            player.pet.unFusion();
        }
        ChangeMapService.gI().exitMap(player.pet);
        player.pet.dispose();
        player.pet = null;
        createNormalPet(player, limitPower);
    }

    public void changeMabuPet(Player player) {
        if (player == null || player.pet == null) {
            return;
        }
        byte limitPower = player.pet.nPoint.limitPower;
        if (player.fusion.typeFusion != ConstPlayer.NON_FUSION) {
            player.pet.unFusion();
        }
        ChangeMapService.gI().exitMap(player.pet);
        player.pet.dispose();
        player.pet = null;
        createMabuPet(player, limitPower);
    }

    public void changeUubPet(Player player) {
        if (player == null || player.pet == null) {
            return;
        }
        byte limitPower = player.pet.nPoint.limitPower;
        int gender = player.pet.gender;
        long startPower = Math.max(40_000_000_000L, player.pet.nPoint != null ? player.pet.nPoint.power : 0L);
        if (player.fusion.typeFusion != ConstPlayer.NON_FUSION) {
            player.pet.unFusion();
        }
        ChangeMapService.gI().exitMap(player.pet);
        player.pet.dispose();
        player.pet = null;
        spawnPetSafe(player, false, true, false, false, false, true, gender, new byte[]{limitPower}, startPower, true,
                "Xin hãy thu nhận tao làm đệ tử");
    }

    public void changeKidBeerPet(Player player) {
        if (player == null || player.pet == null) {
            return;
        }
        byte limitPower = player.pet.nPoint.limitPower;
        int gender = player.pet.gender;
        long startPower = Math.max(40_000_000_000L, player.pet.nPoint != null ? player.pet.nPoint.power : 0L);
        if (player.fusion.typeFusion != ConstPlayer.NON_FUSION) {
            player.pet.unFusion();
        }
        ChangeMapService.gI().exitMap(player.pet);
        player.pet.dispose();
        player.pet = null;
        spawnPetSafe(player, false, false, true, false, false, true, gender, new byte[]{limitPower}, startPower, true,
                "Hãy hợp tác với ta, Kakarot!");
    }

    public void changeJirenPet(Player player) {
        if (player == null || player.pet == null) {
            return;
        }
        byte limitPower = player.pet.nPoint.limitPower;
        int gender = player.pet.gender;
        long startPower = Math.max(40_000_000_000L, player.pet.nPoint != null ? player.pet.nPoint.power : 0L);
        if (player.fusion.typeFusion != ConstPlayer.NON_FUSION) {
            player.pet.unFusion();
        }
        ChangeMapService.gI().exitMap(player.pet);
        player.pet.dispose();
        player.pet = null;
        spawnPetSafe(player, false, false, false, true, false, true, gender, new byte[]{limitPower}, startPower, true,
                "Xin hãy thu nhận tao làm đệ tử");
    }

    public void changeBlackPet(Player player, int gender) {
        if (player == null) {
            return;
        }
        byte limitPower = 0;
        if (player.pet != null) {
            limitPower = player.pet.nPoint.limitPower;
            if (player.fusion.typeFusion != ConstPlayer.NON_FUSION) {
                player.pet.unFusion();
            }
            ChangeMapService.gI().exitMap(player.pet);
            player.pet.dispose();
            player.pet = null;
        }
        createBlackPet(player, gender, limitPower);
    }

    public void changeBlackPet(Player player) {
        if (player == null) {
            return;
        }
        byte limitPower = 0;
        int gender = player.gender;
        if (player.pet != null) {
            limitPower = player.pet.nPoint.limitPower;
            gender = player.pet.gender;
            if (player.fusion.typeFusion != ConstPlayer.NON_FUSION) {
                player.pet.unFusion();
            }
            ChangeMapService.gI().exitMap(player.pet);
            player.pet.dispose();
            player.pet = null;
        }
        createBlackPet(player, gender, limitPower);
    }

    public void changeBlackPet(Player player, int gender, long startPower) {
        if (player == null) {
            return;
        }
        byte limitPower = 0;
        if (player.pet != null) {
            limitPower = player.pet.nPoint.limitPower;
            if (player.fusion.typeFusion != ConstPlayer.NON_FUSION) {
                player.pet.unFusion();
            }
            ChangeMapService.gI().exitMap(player.pet);
            player.pet.dispose();
            player.pet = null;
        }
        final byte finalLimitPower = (startPower >= 50_000_000_000L && limitPower < 5) ? (byte) 5 : limitPower;
        spawnPetSafe(player, false, false, false, false, true, true, gender, new byte[]{finalLimitPower}, startPower, true,
                "Hãy chiêm ngưỡng vẻ đẹp hoàn hảo của ta!");
    }

    public void changeMabuPet(Player player, int gender) {
        if (player == null || player.pet == null) {
            return;
        }
        byte limitPower = player.pet.nPoint.limitPower;
        if (player.fusion.typeFusion != ConstPlayer.NON_FUSION) {
            player.pet.unFusion();
        }
        ChangeMapService.gI().exitMap(player.pet);
        player.pet.dispose();
        player.pet = null;
        createMabuPet(player, gender, limitPower);
    }

    public void changeNamePet(Player player, String name) {
        try {
            if (player == null || player.pet == null || player.inventory == null || name == null) {
                return;
            }
            if (Util.haveSpecialCharacter(name)) {
                Service.gI().sendThongBao(player, "Tên không được chứa ký tự đặc biệt");
                return;
            } else if (name.length() > 10) {
                Service.gI().sendThongBao(player, "Tên quá dài");
                return;
            }
            Pet petRef;
            synchronized (player.inventory) {
                if (player.pet == null) {
                    return;
                }
                item.Item card = InventoryService.gI().findItemBag(player, 400);
                if (card == null || card.quantity < 1) {
                    Service.gI().sendThongBao(player, "Bạn cần thẻ đặt tên đệ tử, mua tại Santa");
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(player, card, 1);
                petRef = player.pet;
                ChangeMapService.gI().exitMap(petRef);
                petRef.name = "$" + name.toLowerCase().trim();
            }
            InventoryService.gI().sendItemBags(player);
            Thread t = new Thread(() -> {
                try {
                    Thread.sleep(1000);
                    if (player.getSession() != null && player.pet == petRef) {
                        Service.gI().chatJustForMe(player, petRef, "Cảm ơn sư phụ đã đặt cho con tên " + name);
                    }
                } catch (Exception e) {
                }
            }, "Pet-Rename-Chat");
            t.setDaemon(true);
            t.start();
        } catch (Exception ex) {

        }
    }

    private int[] getDataPetNormal() {
        int[] petData = new int[5];
        petData[0] = Util.nextInt(40, 105) * 20; //hp
        petData[1] = Util.nextInt(40, 105) * 20; //mp
        petData[2] = Util.nextInt(20, 45); //dame
        petData[3] = Util.nextInt(9, 50); //def
        petData[4] = Util.nextInt(0, 2); //crit
        return petData;
    }

    private int[] getDataPetMabu() {
        int[] petData = new int[5];
        petData[0] = Util.nextInt(40, 105) * 20; //hp
        petData[1] = Util.nextInt(40, 105) * 20; //mp
        petData[2] = Util.nextInt(50, 120); //dame
        petData[3] = Util.nextInt(9, 50); //def
        petData[4] = Util.nextInt(0, 2); //crit
        return petData;
    }

    private int[] getDataPetUub() {
        int[] petData = new int[5];
        petData[0] = 1_000_000; // hp
        petData[1] = 1_000_000; // mp
        petData[2] = 40_000;    // dame
        petData[3] = 2_200;     // def
        petData[4] = 15;        // crit
        return petData;
    }

    private int[] getDataPetKidBeer() {
        int[] petData = new int[5];
        petData[0] = 1_000_000; // hp
        petData[1] = 1_000_000; // mp
        petData[2] = 40_000;    // dame
        petData[3] = 2_200;     // def
        petData[4] = 15;        // crit
        return petData;
    }

    private int[] getDataPetJiren() {
        int[] petData = new int[5];
        petData[0] = 1_000_000; // hp
        petData[1] = 1_000_000; // mp
        petData[2] = 40_000;    // dame
        petData[3] = 2_200;     // def
        petData[4] = 15;        // crit
        return petData;
    }

    private int[] getDataPetBlack() {
        int[] petData = new int[5];
        petData[0] = 700_000; // hp
        petData[1] = 700_000; // mp
        petData[2] = 28_000;  // dame
        petData[3] = 1_200;   // def
        petData[4] = 8;       // crit
        return petData;
    }

    private void createNewPet(Player player, boolean isMabu, boolean isUub, boolean isKidBeer, boolean isJiren, boolean isBlack, byte... gender) {
        int[] data;

        if (isMabu) {
            data = getDataPetMabu();
        } else if (isUub) {
            data = getDataPetUub();
        } else if (isKidBeer) {
            data = getDataPetKidBeer();
        } else if (isJiren) {
            data = getDataPetJiren();
        } else if (isBlack) {
            data = getDataPetBlack();
        } else {
            data = getDataPetNormal();
        }

        Pet pet = new Pet(player);

        pet.name = "$" + (isMabu ? "Mabư" : isUub ? "Uub" : isKidBeer ? "Kid Beer" : isJiren ? "Kid Jiren" : isBlack ? "Đệ Black Goku" : "Đệ tử");

        pet.gender = (gender != null && gender.length != 0) ? gender[0] : (byte) Util.nextInt(0, 2);

        pet.id = player.isPl() ? -player.id : -Math.abs(player.id) - 100000;

        pet.nPoint.power = isUub ? 40000000000L : isMabu ? 1500000L : isKidBeer ? 40000000000L : isJiren ? 40000000000L : isBlack ? 1500000L : 2000L;

        pet.typePet = (byte) (isMabu ? 1 : isUub ? 2 : isKidBeer ? 3 : isJiren ? 4 : isBlack ? 5 : 0);
        pet.type = pet.typePet;

        pet.nPoint.stamina = 1000;
        pet.nPoint.maxStamina = 1000;
        pet.nPoint.hpg = data[0];
        pet.nPoint.mpg = data[1];
        pet.nPoint.dameg = data[2];
        pet.nPoint.defg = data[3];
        pet.nPoint.critg = data[4];

        int itemBodySize = 7;
        if (pet.typePet == 2 || pet.typePet == 3 || pet.typePet == 4) {
            itemBodySize = 10;
        } else if (pet.typePet == 5) {
            itemBodySize = 9;
        }
        for (int i = 0; i < itemBodySize; i++) {
            pet.inventory.itemsBody.add(ItemService.gI().createItemNull());
        }

        int maxSkills = (pet.typePet == 2 || pet.typePet == 3 || pet.typePet == 4) ? 6 : (pet.typePet == 5 ? 5 : 4);
        pet.playerSkill.skills.add(SkillUtil.createSkill(Util.nextInt(0, 2) * 2, 1));
        for (int i = 1; i < maxSkills; i++) {
            pet.playerSkill.skills.add(SkillUtil.createEmptySkill());
        }

        pet.nPoint.setFullHpMp();
        player.pet = pet;
    }

    public static void Pet2(Player pl, int h, int b, int l) {
        if (pl.newPet != null) {
            pl.newPet.dispose();
        }
        pl.newPet = new NewPet(pl, (short) h, (short) b, (short) l);
        pl.newPet.name = "$";
        pl.newPet.gender = pl.gender;
        pl.newPet.nPoint.tiemNang = 1;
        pl.newPet.nPoint.power = 1;
        pl.newPet.nPoint.limitPower = 1;
        pl.newPet.nPoint.hpg = 500000000;
        pl.newPet.nPoint.mpg = 500000000;
        pl.newPet.nPoint.hp = 500000000;
        pl.newPet.nPoint.mp = 500000000;
        pl.newPet.nPoint.dameg = 1;
        pl.newPet.nPoint.defg = 1;
        pl.newPet.nPoint.critg = 1;
        pl.newPet.nPoint.stamina = 1;
        pl.newPet.nPoint.setBasePoint();
        pl.newPet.nPoint.setFullHpMp();
    }
}
