package com.desktopdocshare;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URL;
import java.sql.Connection;
import java.sql.Statement;

/**
 * 测试工具 — 从 classpath 执行 schema.sql
 */
public class TestSchemaRunner {

    public static void execute(Connection conn) throws Exception {
        URL url = TestSchemaRunner.class.getClassLoader().getResource("db/schema.sql");
        if (url == null) throw new RuntimeException("schema.sql not found in classpath");

        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(url.openStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("--")) continue;
                // 去掉内联注释（-- 之后的内容）
                int commentIdx = line.indexOf("--");
                if (commentIdx >= 0) {
                    line = line.substring(0, commentIdx).trim();
                }
                if (line.isEmpty()) continue;
                sb.append(line).append("\n");
            }
        }

        String all = sb.toString();
        // 简单按分号切割
        String[] statements = all.split(";");
        try (Statement stmt = conn.createStatement()) {
            for (String s : statements) {
                s = s.trim();
                if (s.isEmpty()) continue;
                stmt.executeUpdate(s);
            }
        }
    }
}
