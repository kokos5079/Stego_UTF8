import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class TextProcess {

    // Невидимые символы UTF-8 для кодирования битов
    private static final char ZERO_BIT = '\u200B'; // Zero Width Space (0)
    private static final char ONE_BIT = '\u200C';  // Zero Width Non-Joiner (1)

    public String extractText(File f) throws IOException {
        validateFile(f);
        String content = Files.readString(f.toPath(), StandardCharsets.UTF_8);
        validateContainer(content);
        return content;
    }

    public String clearZeroWidthChars(String text) {
        validateContainer(text);

        StringBuilder cleaned = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c != ZERO_BIT && c != ONE_BIT) {
                cleaned.append(c);
            }
        }

        String result = cleaned.toString();
        validateContainer(result);
        return result;
    }

    public String encodeZWC(String container, byte[] data) {
        String cleanContainer = clearZeroWidthChars(container);
        validateEncode(cleanContainer, data);

        byte[] lengthBytes = ByteBuffer.allocate(4).putInt(data.length).array();
        StringBuilder hiddenPayload = new StringBuilder();

        // 1. Кодируем 4 байта длины сообщения (32 бита)
        appendBytesAsZWC(hiddenPayload, lengthBytes);
        // 2. Кодируем сами данные
        appendBytesAsZWC(hiddenPayload, data);

        // Вставляем невидимую последовательность после первого символа очищенного контейнера
        return cleanContainer.charAt(0) + hiddenPayload.toString() + cleanContainer.substring(1);
    }

    private void appendBytesAsZWC(StringBuilder sb, byte[] bytes) {
        for (byte b : bytes) {
            for (int bitIndex = 7; bitIndex >= 0; bitIndex--) {
                int bit = (b >> bitIndex) & 1;
                sb.append(bit == 1 ? ONE_BIT : ZERO_BIT);
            }
        }
    }

    public byte[] decodeZWC(String stegoText) {
        validateContainer(stegoText);

        // Собираем только ZWC-символы из текста
        StringBuilder bits = new StringBuilder();
        for (char c : stegoText.toCharArray()) {
            if (c == ZERO_BIT) bits.append('0');
            else if (c == ONE_BIT) bits.append('1');
        }

        if (bits.length() < 32) {
            throw new IllegalArgumentException("Скрытое сообщение не найдено или повреждено.");
        }

        // Читаем первые 32 бита (длина сообщения)
        byte[] lengthBytes = extractBytesFromBits(bits, 0, 4);
        int dataLength = ByteBuffer.wrap(lengthBytes).getInt();

        validateDataLength(dataLength, bits.length());

        // Читаем само сообщение
        return extractBytesFromBits(bits, 32, dataLength);
    }

    private byte[] extractBytesFromBits(StringBuilder bits, int bitOffset, int byteCount) {
        byte[] result = new byte[byteCount];
        int currentBitPos = bitOffset;

        for (int i = 0; i < byteCount; i++) {
            byte currentByte = 0;
            for (int bitIndex = 7; bitIndex >= 0; bitIndex--) {
                int bit = bits.charAt(currentBitPos++) == '1' ? 1 : 0;
                currentByte = (byte) (currentByte | (bit << bitIndex));
            }
            result[i] = currentByte;
        }
        return result;
    }

    public void saveText(String text, File out) throws IOException {
        if (out == null) {
            throw new IllegalArgumentException("Не указан файл для сохранения.");
        }
        Files.writeString(out.toPath(), text, StandardCharsets.UTF_8);
    }

    // ========= МЕТОДЫ ДЛЯ ВАЛИДАЦИИ =========

    private void validateFile(File f) {
        if (f == null || !f.exists() || !f.isFile()) {
            throw new IllegalArgumentException("Файл не найден или не доступен.");
        }
    }

    private void validateContainer(String text) {
        if (text == null || text.isEmpty()) {
            throw new IllegalArgumentException("Текстовый файл пуст.");
        }
    }

    private void validateEncode(String container, byte[] data) {
        validateContainer(container);
        if (data == null || data.length == 0) {
            throw new IllegalArgumentException("Отсутствуют данные для встраивания.");
        }
    }

    private void validateDataLength(int dataLength, int totalBitsAvailable) {
        int maxBytes = (totalBitsAvailable - 32) / 8;
        if (dataLength <= 0 || dataLength > maxBytes) {
            throw new IllegalArgumentException("Неверная длина скрытого сообщения.");
        }
    }
}