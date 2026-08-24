package io.github.textmacro.automation.script;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 脚本解析器 - 从文本文件解析脚本
 *
 * 脚本格式:
 * # 注释行
 * key=ENTER         # 按键
 * delay=100         # 延迟(毫秒)
 */
public class ScriptParser {

    public static Script parseFile(Path filePath) throws IOException {
        List<String> lines = Files.readAllLines(filePath, StandardCharsets.UTF_8);
        String scriptName = filePath.getFileName().toString().replaceFirst("\\.txt$", "");
        return parse(scriptName, lines);
    }

    public static Script parseString(String name, String content) {
        String[] lines = content.split("\n");
        List<String> lineList = new ArrayList<>();
        for (String line : lines) {
            lineList.add(line);
        }
        return parse(name, lineList);
    }

    private static Script parse(String name, List<String> lines) {
        Script script = new Script(name);

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();

            // 跳过空行和注释
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }

            // 移除行尾注释
            int commentPos = line.indexOf('#');
            if (commentPos > 0) {
                line = line.substring(0, commentPos).trim();
            }

            try {
                ScriptAction action = parseLine(line);
                if (action != null) {
                    script.addAction(action);
                }
            } catch (Exception e) {
                System.err.println("脚本第" + (i + 1) + "行解析失败: " + line);
                System.err.println("错误: " + e.getMessage());
            }
        }

        return script;
    }

    private static ScriptAction parseLine(String line) {
        if (!line.contains("=")) {
            throw new IllegalArgumentException("无效的脚本行，必须包含'=': " + line);
        }

        String[] parts = line.split("=", 2);
        String command = parts[0].trim().toLowerCase();
        String value = parts[1].trim();

        switch (command) {
            case "key":
                return KeyPressAction.fromString(value);

            case "delay":
                int delayMs = Integer.parseInt(value);
                return new DelayAction(delayMs);

            default:
                throw new IllegalArgumentException("未知的命令: " + command);
        }
    }
}
