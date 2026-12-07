import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class TextProcess {

    // Похожие пары символов по 2 байта в UTF-8 (0 -> обычный, 1 -> греческий двойник)
    private static final char[][] PAIRS = {
        {'о', 'ο'},
        {'О', 'Ο'},
        {'А', 'Α'},
        {'В', 'Β'},
        {'Е', 'Ε'},
        {'К', 'Κ'},
        {'М', 'Μ'},
        {'Н', 'Η'},
        {'Р', 'Ρ'},
        {'Т', 'Τ'},
        {'Х', 'Χ'}
    };

    private static final Map<Character, Character> TO_ONE = new HashMap<>();
    private static final Map<Character, Character> TO_ZERO = new HashMap<>();

    static {
        for (char[] pair : PAIRS) {
            TO_ONE.put(pair[0], pair[1]);
            TO_ZERO.put(pair[1], pair[0]);
        }
    }

    public String readText(File file) throws IOException {
        if (file == null || !file.isFile()) {
            throw new IllegalArgumentException("Файл не найден.");
        }
        String text = Files.readString(file.toPath(), StandardCharsets.UTF_8);
        if (text.isEmpty()) {
            throw new IllegalArgumentException("Файл пуст.");
        }
        return text;
    }

    public void writeText(String text, File file) throws IOException {
        if (file == null) {
            throw new IllegalArgumentException("Не указан файл для сохранения.");
        }
        Files.writeString(file.toPath(), text, StandardCharsets.UTF_8);
    }

    // Максимальная вместимость в байтах (минус 4 байта на длину сообщения)
    public int getCapacityBytes(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        int slots = findSlots(text).size();
        return Math.max(0, slots / 8 - 4);
    }

    // Убирает старые двойники перед встраиванием
    public String clearMarks(String text) {
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            sb.append(TO_ZERO.getOrDefault(c, c));
        }
        return sb.toString();
    }

    public String encode(String container, byte[] secretData, String password) {
        if (secretData == null || secretData.length == 0) {
            throw new IllegalArgumentException("Введите сообщение.");
        }

        String clean = clearMarks(container);
        byte[] encrypted = SimpleCipher.process(secretData, password);

        List<Integer> slots = findSlots(clean);
        int maxBytes = slots.size() / 8 - 4;
        if (encrypted.length > maxBytes) {
            throw new IllegalArgumentException(
                "Сообщение не помещается: нужно " + encrypted.length + " байт, доступно " + Math.max(0, maxBytes) + " байт."
            );
        }

        shuffleSlots(slots, password);

        // Первые 4 байта — длина сообщения, затем сами байты
        byte[] lenBytes = ByteBuffer.allocate(4).putInt(encrypted.length).array();
        String bits = bytesToBits(lenBytes) + bytesToBits(encrypted);

        char[] chars = clean.toCharArray();
        for (int i = 0; i < bits.length(); i++) {
            if (bits.charAt(i) == '1') {
                int pos = slots.get(i);
                chars[pos] = TO_ONE.get(chars[pos]);
            }
        }
        return new String(chars);
    }

    public byte[] decode(String stegoText, String password) {
        List<Integer> slots = findSlots(stegoText);
        if (slots.size() < 32) {
            throw new IllegalArgumentException("Скрытое сообщение не найдено.");
        }

        shuffleSlots(slots, password);

        StringBuilder bits = new StringBuilder(slots.size());
        for (int pos : slots) {
            bits.append(TO_ZERO.containsKey(stegoText.charAt(pos)) ? '1' : '0');
        }

        int len = ByteBuffer.wrap(bitsToBytes(bits.substring(0, 32))).getInt();
        int maxBytes = (bits.length() - 32) / 8;
        if (len <= 0 || len > maxBytes) {
            throw new IllegalArgumentException("Неверный пароль или повреждённые данные.");
        }

        byte[] encrypted = bitsToBytes(bits.substring(32, 32 + len * 8));
        return SimpleCipher.process(encrypted, password);
    }

    private List<Integer> findSlots(String text) {
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (TO_ONE.containsKey(c) || TO_ZERO.containsKey(c)) {
                slots.add(i);
            }
        }
        return slots;
    }

    private void shuffleSlots(List<Integer> slots, String password) {
        if (password != null && !password.isEmpty()) {
            Collections.shuffle(slots, new Random(SimpleCipher.makeSeed(password)));
        }
    }

    private String bytesToBits(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 8);
        for (byte b : bytes) {
            for (int bit = 7; bit >= 0; bit--) {
                sb.append(((b >> bit) & 1) == 1 ? '1' : '0');
            }
        }
        return sb.toString();
    }

    private byte[] bitsToBytes(String bits) {
        byte[] out = new byte[bits.length() / 8];
        for (int i = 0; i < out.length; i++) {
            int val = 0;
            for (int bit = 0; bit < 8; bit++) {
                val = (val << 1) | (bits.charAt(i * 8 + bit) == '1' ? 1 : 0);
            }
            out[i] = (byte) val;
        }
        return out;
    }
}