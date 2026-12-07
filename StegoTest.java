import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public class StegoTest {

    public static void main(String[] args) {
        testCipher();
        testEncodeDecode();
        testSizeNotChanged();
        testWrongPassword();
        testOverflow();
        runBenchmark();
        System.out.println("Все проверки прошли.");
    }

    private static void testCipher() {
        byte[] src = "Секретное сообщение".getBytes(StandardCharsets.UTF_8);
        byte[] enc = SimpleCipher.process(src, "key1");
        byte[] dec = SimpleCipher.process(enc, "key1");
        assert !Arrays.equals(src, enc);
        assert Arrays.equals(src, dec);
    }

    private static void testEncodeDecode() {
        String container = makeContainer(50);
        String secret = "Привет, это тест!";
        TextProcess tp = new TextProcess();

        String stego = tp.encode(container, secret.getBytes(StandardCharsets.UTF_8), "pass");
        String out = new String(tp.decode(stego, "pass"), StandardCharsets.UTF_8);
        assert secret.equals(out);
    }

    private static void testSizeNotChanged() {
        String container = makeContainer(30);
        TextProcess tp = new TextProcess();
        String stego = tp.encode(container, "Тест".getBytes(StandardCharsets.UTF_8), "pass");
        assert container.getBytes(StandardCharsets.UTF_8).length == stego.getBytes(StandardCharsets.UTF_8).length;
    }

    private static void testWrongPassword() {
        String container = makeContainer(60);
        String secret = "Очень секретный текст";
        TextProcess tp = new TextProcess();
        String stego = tp.encode(container, secret.getBytes(StandardCharsets.UTF_8), "right");

        try {
            String out = new String(tp.decode(stego, "wrong"), StandardCharsets.UTF_8);
            assert !secret.equals(out);
        } catch (IllegalArgumentException ignored) {
            // Отказ при неверном пароле тоже нормален
        }
    }

    private static void testOverflow() {
        TextProcess tp = new TextProcess();
        try {
            tp.encode("Короткий текст.", "Слишком длинное сообщение".getBytes(StandardCharsets.UTF_8), "pass");
            assert false;
        } catch (IllegalArgumentException ignored) {
        }
    }

    private static void runBenchmark() {
        TextProcess tp = new TextProcess();
        int[] sizes = {50, 250, 1000};
        System.out.println("Контейнер (Б) | Вместимость (Б) | Данные (Б) | Встраивание (мс) | Извлечение (мс)");

        for (int n : sizes) {
            String container = makeContainer(n);
            int cap = tp.getCapacityBytes(container);
            byte[] payload = new byte[Math.max(8, cap / 2)];
            Arrays.fill(payload, (byte) 'x');

            // Прогрев
            String warm = tp.encode(container, payload, "bench");
            tp.decode(warm, "bench");

            int runs = 100;
            long t1 = System.nanoTime();
            String stego = null;
            for (int i = 0; i < runs; i++) {
                stego = tp.encode(container, payload, "bench");
            }
            double encMs = (System.nanoTime() - t1) / 1_000_000.0 / runs;

            long t2 = System.nanoTime();
            for (int i = 0; i < runs; i++) {
                tp.decode(stego, "bench");
            }
            double decMs = (System.nanoTime() - t2) / 1_000_000.0 / runs;

            System.out.printf("%13d | %15d | %10d | %16.4f | %15.4f%n",
                    container.getBytes(StandardCharsets.UTF_8).length, cap, payload.length, encMs, decMs);
        }
    }

    private static String makeContainer(int repeats) {
        String s = "Обычный текст в кодировке UTF-8 для проверки работы алгоритма стеганографии. ";
        return s.repeat(repeats);
    }
}