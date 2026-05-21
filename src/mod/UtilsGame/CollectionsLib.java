package mod.UtilsGame;

import java.util.Random;

public class CollectionsLib {

    public static class ArrayList {
        private Object[] items;
        private int size;
        
        public ArrayList() {
            this(10);
        }
        
        public ArrayList(int capacity) {
            items = new Object[capacity];
            size = 0;
        }
        
        public void add(Object item) {
            ensureCapacity();
            items[size++] = item;
        }
        
        public void add(int index, Object item) {
            if (index < 0 || index > size) throw new IndexOutOfBoundsException();
            ensureCapacity();
            System.arraycopy(items, index, items, index + 1, size - index);
            items[index] = item;
            size++;
        }
        
        public Object get(int index) {
            if (index < 0 || index >= size) throw new IndexOutOfBoundsException();
            return items[index];
        }
        
        public Object remove(int index) {
            if (index < 0 || index >= size) throw new IndexOutOfBoundsException();
            Object old = items[index];
            int moved = size - index - 1;
            if (moved > 0) {
                System.arraycopy(items, index + 1, items, index, moved);
            }
            items[--size] = null;
            return old;
        }
        
        public boolean remove(Object item) {
            for (int i = 0; i < size; i++) {
                if (items[i] == null ? item == null : items[i].equals(item)) {
                    remove(i);
                    return true;
                }
            }
            return false;
        }
        
        public int size() {
            return size;
        }
        
        public boolean isEmpty() {
            return size == 0;
        }
        
        public void clear() {
            for (int i = 0; i < size; i++) {
                items[i] = null;
            }
            size = 0;
        }
        
        public boolean contains(Object item) {
            return indexOf(item) >= 0;
        }
        
        public int indexOf(Object item) {
            for (int i = 0; i < size; i++) {
                if (items[i] == null ? item == null : items[i].equals(item)) {
                    return i;
                }
            }
            return -1;
        }
        
        public Object set(int index, Object item) {
            if (index < 0 || index >= size) throw new IndexOutOfBoundsException();
            Object old = items[index];
            items[index] = item;
            return old;
        }
        
        private void ensureCapacity() {
            if (size == items.length) {
                int newCapacity = items.length + (items.length >> 1);
                Object[] newItems = new Object[newCapacity];
                System.arraycopy(items, 0, newItems, 0, size);
                items = newItems;
            }
        }
    }
    
    public static class HashMap {
        private static class Entry {
            Object key;
            Object value;
            Entry next;
            int hash;
            
            Entry(Object key, Object value, int hash, Entry next) {
                this.key = key;
                this.value = value;
                this.hash = hash;
                this.next = next;
            }
        }
        
        private Entry[] table;
        private int size;
        private int threshold;
        
        public HashMap() {
            this(16);
        }
        
        public HashMap(int capacity) {
            table = new Entry[capacity];
            threshold = (int)(capacity * 0.75f);
            size = 0;
        }
        
        public Object put(Object key, Object value) {
            if (key == null) throw new NullPointerException();
            int hash = key.hashCode();
            int index = (hash & 0x7FFFFFFF) % table.length;
            
            for (Entry e = table[index]; e != null; e = e.next) {
                if (e.hash == hash && e.key.equals(key)) {
                    Object old = e.value;
                    e.value = value;
                    return old;
                }
            }
            
            if (size >= threshold) {
                resize();
                index = (hash & 0x7FFFFFFF) % table.length;
            }
            
            table[index] = new Entry(key, value, hash, table[index]);
            size++;
            return null;
        }
        
        public Object get(Object key) {
            if (key == null) return null;
            int hash = key.hashCode();
            int index = (hash & 0x7FFFFFFF) % table.length;
            
            for (Entry e = table[index]; e != null; e = e.next) {
                if (e.hash == hash && e.key.equals(key)) {
                    return e.value;
                }
            }
            return null;
        }
        
        public Object remove(Object key) {
            if (key == null) return null;
            int hash = key.hashCode();
            int index = (hash & 0x7FFFFFFF) % table.length;
            
            Entry prev = null;
            Entry e = table[index];
            
            while (e != null) {
                if (e.hash == hash && e.key.equals(key)) {
                    if (prev == null) {
                        table[index] = e.next;
                    } else {
                        prev.next = e.next;
                    }
                    size--;
                    return e.value;
                }
                prev = e;
                e = e.next;
            }
            return null;
        }
        
        public boolean containsKey(Object key) {
            return get(key) != null;
        }
        
        public int size() {
            return size;
        }
        
        public boolean isEmpty() {
            return size == 0;
        }
        
        public void clear() {
            for (int i = 0; i < table.length; i++) {
                table[i] = null;
            }
            size = 0;
        }
        
        public ArrayList keySet() {
            ArrayList keys = new ArrayList();
            for (int i = 0; i < table.length; i++) {
                for (Entry e = table[i]; e != null; e = e.next) {
                    keys.add(e.key);
                }
            }
            return keys;
        }
        
        public ArrayList values() {
            ArrayList vals = new ArrayList();
            for (int i = 0; i < table.length; i++) {
                for (Entry e = table[i]; e != null; e = e.next) {
                    vals.add(e.value);
                }
            }
            return vals;
        }
        
        private void resize() {
            Entry[] oldTable = table;
            table = new Entry[oldTable.length * 2];
            threshold = (int)(table.length * 0.75f);
            
            for (int i = 0; i < oldTable.length; i++) {
                Entry e = oldTable[i];
                while (e != null) {
                    Entry next = e.next;
                    int index = (e.hash & 0x7FFFFFFF) % table.length;
                    e.next = table[index];
                    table[index] = e;
                    e = next;
                }
            }
        }
    }
    
    public static class LinkedList {
        private static class Node {
            Object data;
            Node next;
            Node prev;
            
            Node(Object data) {
                this.data = data;
            }
        }
        
        private Node first;
        private Node last;
        private int size;
        
        public LinkedList() {
            first = null;
            last = null;
            size = 0;
        }
        
        public void add(Object item) {
            addLast(item);
        }
        
        public void addFirst(Object item) {
            Node newNode = new Node(item);
            if (first == null) {
                first = last = newNode;
            } else {
                newNode.next = first;
                first.prev = newNode;
                first = newNode;
            }
            size++;
        }
        
        public void addLast(Object item) {
            Node newNode = new Node(item);
            if (last == null) {
                first = last = newNode;
            } else {
                newNode.prev = last;
                last.next = newNode;
                last = newNode;
            }
            size++;
        }
        
        public Object get(int index) {
            return getNode(index).data;
        }
        
        public Object getFirst() {
            if (first == null) throw new RuntimeException("Empty list");
            return first.data;
        }
        
        public Object getLast() {
            if (last == null) throw new RuntimeException("Empty list");
            return last.data;
        }
        
        public Object removeFirst() {
            if (first == null) throw new RuntimeException("Empty list");
            Object data = first.data;
            first = first.next;
            if (first == null) {
                last = null;
            } else {
                first.prev = null;
            }
            size--;
            return data;
        }
        
        public Object removeLast() {
            if (last == null) throw new RuntimeException("Empty list");
            Object data = last.data;
            last = last.prev;
            if (last == null) {
                first = null;
            } else {
                last.next = null;
            }
            size--;
            return data;
        }
        
        public Object remove(int index) {
            Node node = getNode(index);
            return removeNode(node);
        }
        
        public boolean remove(Object item) {
            for (Node node = first; node != null; node = node.next) {
                if (node.data == null ? item == null : node.data.equals(item)) {
                    removeNode(node);
                    return true;
                }
            }
            return false;
        }
        
        public int size() {
            return size;
        }
        
        public boolean isEmpty() {
            return size == 0;
        }
        
        public void clear() {
            first = last = null;
            size = 0;
        }
        
        public boolean contains(Object item) {
            for (Node node = first; node != null; node = node.next) {
                if (node.data == null ? item == null : node.data.equals(item)) {
                    return true;
                }
            }
            return false;
        }
        
        private Node getNode(int index) {
            if (index < 0 || index >= size) throw new IndexOutOfBoundsException();
            Node node;
            if (index < size / 2) {
                node = first;
                for (int i = 0; i < index; i++) {
                    node = node.next;
                }
            } else {
                node = last;
                for (int i = size - 1; i > index; i--) {
                    node = node.prev;
                }
            }
            return node;
        }
        
        private Object removeNode(Node node) {
            Object data = node.data;
            if (node.prev == null) {
                first = node.next;
            } else {
                node.prev.next = node.next;
            }
            if (node.next == null) {
                last = node.prev;
            } else {
                node.next.prev = node.prev;
            }
            size--;
            return data;
        }
    }
    
    public static class PriorityQueue {
        private ArrayList heap;
        private Comparator comparator;
        
        public PriorityQueue() {
            this(null);
        }
        
        public PriorityQueue(Comparator comparator) {
            this.heap = new ArrayList();
            this.comparator = comparator;
        }
        
        public void add(Object item) {
            heap.add(item);
            siftUp(heap.size() - 1);
        }
        
        public Object poll() {
            if (heap.isEmpty()) return null;
            Object result = heap.get(0);
            Object last = heap.remove(heap.size() - 1);
            if (!heap.isEmpty()) {
                heap.set(0, last);
                siftDown(0);
            }
            return result;
        }
        
        public Object peek() {
            return heap.isEmpty() ? null : heap.get(0);
        }
        
        public int size() {
            return heap.size();
        }
        
        public boolean isEmpty() {
            return heap.isEmpty();
        }
        
        public void clear() {
            heap.clear();
        }
        
        private void siftUp(int index) {
            Object item = heap.get(index);
            while (index > 0) {
                int parent = (index - 1) / 2;
                Object parentItem = heap.get(parent);
                if (compare(item, parentItem) >= 0) break;
                heap.set(index, parentItem);
                index = parent;
            }
            heap.set(index, item);
        }
        
        private void siftDown(int index) {
            Object item = heap.get(index);
            int half = heap.size() / 2;
            while (index < half) {
                int child = 2 * index + 1;
                Object childItem = heap.get(child);
                int right = child + 1;
                if (right < heap.size() && compare(childItem, heap.get(right)) > 0) {
                    child = right;
                    childItem = heap.get(right);
                }
                if (compare(item, childItem) <= 0) break;
                heap.set(index, childItem);
                index = child;
            }
            heap.set(index, item);
        }
        
        private int compare(Object o1, Object o2) {
            if (comparator != null) {
                return comparator.compare(o1, o2);
            }
            return ((Comparable)o1).compareTo(o2);
        }
    }
    
    public interface Comparator {
        int compare(Object o1, Object o2);
    }
    
    public interface Comparable {
        int compareTo(Object o);
    }
    
    public static class Collections {
        
        public static void sort(ArrayList list) {
            sort(list, null);
        }
        
        public static void sort(ArrayList list, Comparator c) {
            Object[] array = new Object[list.size()];
            for (int i = 0; i < list.size(); i++) {
                array[i] = list.get(i);
            }
            quickSort(array, 0, array.length - 1, c);
            for (int i = 0; i < list.size(); i++) {
                list.set(i, array[i]);
            }
        }
        
        private static void quickSort(Object[] array, int low, int high, Comparator c) {
            if (low < high) {
                int pi = partition(array, low, high, c);
                quickSort(array, low, pi - 1, c);
                quickSort(array, pi + 1, high, c);
            }
        }
        
        private static int partition(Object[] array, int low, int high, Comparator c) {
            Object pivot = array[high];
            int i = low - 1;
            for (int j = low; j < high; j++) {
                if (compare(array[j], pivot, c) <= 0) {
                    i++;
                    Object temp = array[i];
                    array[i] = array[j];
                    array[j] = temp;
                }
            }
            Object temp = array[i + 1];
            array[i + 1] = array[high];
            array[high] = temp;
            return i + 1;
        }
        
        private static int compare(Object o1, Object o2, Comparator c) {
            if (c != null) {
                return c.compare(o1, o2);
            }
            return ((Comparable)o1).compareTo(o2);
        }
        
        public static void reverse(ArrayList list) {
            int size = list.size();
            for (int i = 0; i < size / 2; i++) {
                Object temp = list.get(i);
                list.set(i, list.get(size - 1 - i));
                list.set(size - 1 - i, temp);
            }
        }
        
        public static int binarySearch(ArrayList list, Object key) {
            return binarySearch(list, key, null);
        }
        
        public static int binarySearch(ArrayList list, Object key, Comparator c) {
            int low = 0;
            int high = list.size() - 1;
            
            while (low <= high) {
                int mid = (low + high) / 2;
                Object midVal = list.get(mid);
                int cmp = compare(midVal, key, c);
                
                if (cmp < 0) {
                    low = mid + 1;
                } else if (cmp > 0) {
                    high = mid - 1;
                } else {
                    return mid;
                }
            }
            return -(low + 1);
        }
        
        public static Object min(ArrayList list) {
            return min(list, null);
        }
        
        public static Object min(ArrayList list, Comparator c) {
            if (list.isEmpty()) throw new RuntimeException("Empty list");
            Object min = list.get(0);
            for (int i = 1; i < list.size(); i++) {
                Object item = list.get(i);
                if (compare(item, min, c) < 0) {
                    min = item;
                }
            }
            return min;
        }
        
        public static Object max(ArrayList list) {
            return max(list, null);
        }
        
        public static Object max(ArrayList list, Comparator c) {
            if (list.isEmpty()) throw new RuntimeException("Empty list");
            Object max = list.get(0);
            for (int i = 1; i < list.size(); i++) {
                Object item = list.get(i);
                if (compare(item, max, c) > 0) {
                    max = item;
                }
            }
            return max;
        }

        public static void shuffle(ArrayList list, Random random) {
            int size = list.size();
            for (int i = size - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                Object temp = list.get(i);
                list.set(i, list.get(j));
                list.set(j, temp);
            }
        }
    }
    
    public static class StringBuilder {
        private char[] buffer;
        private int length;
        
        public StringBuilder() {
            this(16);
        }
        
        public StringBuilder(int capacity) {
            buffer = new char[capacity];
            length = 0;
        }
        
        public StringBuilder(String str) {
            this(str.length() + 16);
            append(str);
        }
        
        public StringBuilder append(String str) {
            if (str == null) str = "null";
            int len = str.length();
            ensureCapacity(length + len);
            str.getChars(0, len, buffer, length);
            length += len;
            return this;
        }
        
        public StringBuilder append(char c) {
            ensureCapacity(length + 1);
            buffer[length++] = c;
            return this;
        }
        
        public StringBuilder append(int i) {
            return append(String.valueOf(i));
        }
        
        public StringBuilder append(long l) {
            return append(String.valueOf(l));
        }
        
        public StringBuilder append(boolean b) {
            return append(String.valueOf(b));
        }
        
        public StringBuilder append(Object obj) {
            return append(obj == null ? "null" : obj.toString());
        }
        
        public StringBuilder insert(int offset, String str) {
            if (offset < 0 || offset > length) throw new IndexOutOfBoundsException();
            if (str == null) str = "null";
            int len = str.length();
            ensureCapacity(length + len);
            System.arraycopy(buffer, offset, buffer, offset + len, length - offset);
            str.getChars(0, len, buffer, offset);
            length += len;
            return this;
        }
        
        public StringBuilder delete(int start, int end) {
            if (start < 0 || start > length || start > end) throw new IndexOutOfBoundsException();
            if (end > length) end = length;
            int len = end - start;
            if (len > 0) {
                System.arraycopy(buffer, end, buffer, start, length - end);
                length -= len;
            }
            return this;
        }
        
        public StringBuilder deleteCharAt(int index) {
            if (index < 0 || index >= length) throw new IndexOutOfBoundsException();
            System.arraycopy(buffer, index + 1, buffer, index, length - index - 1);
            length--;
            return this;
        }
        
        public StringBuilder reverse() {
            for (int i = 0; i < length / 2; i++) {
                char temp = buffer[i];
                buffer[i] = buffer[length - 1 - i];
                buffer[length - 1 - i] = temp;
            }
            return this;
        }
        
        public char charAt(int index) {
            if (index < 0 || index >= length) throw new IndexOutOfBoundsException();
            return buffer[index];
        }
        
        public void setCharAt(int index, char c) {
            if (index < 0 || index >= length) throw new IndexOutOfBoundsException();
            buffer[index] = c;
        }
        
        public int length() {
            return length;
        }
        
        public void setLength(int newLength) {
            if (newLength < 0) throw new IndexOutOfBoundsException();
            ensureCapacity(newLength);
            if (newLength > length) {
                for (int i = length; i < newLength; i++) {
                    buffer[i] = '\0';
                }
            }
            length = newLength;
        }
        
        public String toString() {
            return new String(buffer, 0, length);
        }
        
        public String substring(int start) {
            return substring(start, length);
        }
        
        public String substring(int start, int end) {
            if (start < 0 || end > length || start > end) throw new IndexOutOfBoundsException();
            return new String(buffer, start, end - start);
        }
        
        private void ensureCapacity(int minimumCapacity) {
            if (minimumCapacity > buffer.length) {
                int newCapacity = (buffer.length + 1) * 2;
                if (newCapacity < minimumCapacity) {
                    newCapacity = minimumCapacity;
                }
                char[] newBuffer = new char[newCapacity];
                System.arraycopy(buffer, 0, newBuffer, 0, length);
                buffer = newBuffer;
            }
        }
    }
}