import java.nio.charset.StandardCharsets;

public class SimpleCipher {

    // Потоковое XOR-шифрование (гаммирование): повторный вызов расшифровывает данные
    public static byte[] process(byte[] data, String password) {
        if (data == null || data.length == 0) {
            return new byte[0];
        }
        if (password == null || password.isEmpty()) {
            return data.clone();
        }

        long seed = makeSeed(password);
        byte[] out = new byte[data.length];

        for (int i = 0; i < data.length; i++) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            byte gammaByte = (byte) (seed >>> 56);
            out[i] = (byte) (data[i] ^ gammaByte);
        }
        return out;
    }

    // Простой перевод пароля в число (FNV-1a)
    static long makeSeed(String password) {
        long seed = 0xCBF29CE484222325L;
        for (byte b : password.getBytes(StandardCharsets.UTF_8)) {
            seed ^= (b & 0xFF);
            seed *= 0x100000001B3L;
        }
        return seed;
    }
}