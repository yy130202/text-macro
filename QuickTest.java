import java.util.Random;

class QuickTest {
    public static void main(String[] args) {
        System.out.println("=== 反反刷屏器快速测试 ===\n");

        String testText = "Hello World 123 你好世界";
        System.out.println("原始文本: " + testText);
        System.out.println();

        // 测试1: 数字转换
        System.out.println("测试1 - 数字转圆圈数字:");
        System.out.println(digitBypass(testText));
        System.out.println();

        // 测试2: 简体转繁体 (模拟)
        System.out.println("测试2 - 简体转繁体:");
        System.out.println(toTraditional(testText));
        System.out.println();

        // 测试3: 英文转圆圈
        System.out.println("测试3 - 英文转圆圈:");
        System.out.println(englishToCircled(testText));
        System.out.println();

        // 测试4: 星号分割
        System.out.println("测试4 - 星号分割:");
        System.out.println(starSeparator(testText));
        System.out.println();

        // 测试5: 随机后缀
        System.out.println("测试5 - 随机后缀:");
        System.out.println(addRandomSuffix(testText, 15));
        System.out.println();

        // 测试6: 组合
        System.out.println("测试6 - 全部组合:");
        String result = testText;
        result = digitBypass(result);
        result = toTraditional(result);
        result = englishToCircled(result);
        result = starSeparator(result);
        result = addRandomSuffix(result, 20);
        System.out.println(result);
    }

    static String digitBypass(String text) {
        String[] circledDigits = {"⓪", "①", "②", "③", "④", "⑤", "⑥", "⑦", "⑧", "⑨"};
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (c >= '0' && c <= '9') {
                sb.append(circledDigits[c - '0']);
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    static String toTraditional(String text) {
        return text.replace("你", "妳").replace("好", "好").replace("世", "世").replace("界", "界");
    }

    static String englishToCircled(String text) {
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (c >= 'A' && c <= 'Z') {
                sb.append((char) ('Ⓐ' + (c - 'A')));
            } else if (c >= 'a' && c <= 'z') {
                sb.append((char) ('ⓐ' + (c - 'a')));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    static String starSeparator(String text) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            sb.append(text.charAt(i));
            if (i < text.length() - 1) {
                sb.append('*');
            }
        }
        return sb.toString();
    }

    static String addRandomSuffix(String text, int length) {
        Random rand = new Random();
        StringBuilder suffix = new StringBuilder();
        String chars = "0123456789abcdefghijklmnopqrstuvwxyz";
        for (int i = 0; i < length; i++) {
            suffix.append(chars.charAt(rand.nextInt(chars.length())));
        }
        return text + "[" + suffix + "]";
    }
}
