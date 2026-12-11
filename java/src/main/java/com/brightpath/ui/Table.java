package com.brightpath.ui;

import java.util.List;

/** Small dependency-free table / CSV renderer for the demo output. */
public final class Table {

    private Table() {
    }

    public static void print(String title, List<String> headers, List<String[]> rows) {
        int[] widths = new int[headers.size()];
        for (int i = 0; i < headers.size(); i++) {
            widths[i] = headers.get(i).length();
        }
        for (String[] row : rows) {
            for (int i = 0; i < row.length && i < widths.length; i++) {
                widths[i] = Math.max(widths[i], safe(row[i]).length());
            }
        }

        String line = separator(widths);
        System.out.println(title);
        System.out.println(line);
        printRow(headers.toArray(String[]::new), widths);
        System.out.println(line);
        for (String[] row : rows) {
            printRow(row, widths);
        }
        System.out.println(line);
        System.out.println(rows.size() + " row(s)");
        System.out.println();
    }

    public static void csv(String title, List<String> headers, List<String[]> rows) {
        System.out.println(title);
        System.out.println(String.join(",", headers));
        for (String[] row : rows) {
            String[] escaped = new String[row.length];
            for (int i = 0; i < row.length; i++) {
                escaped[i] = escape(safe(row[i]));
            }
            System.out.println(String.join(",", escaped));
        }
        System.out.println();
    }

    private static void printRow(String[] row, int[] widths) {
        StringBuilder sb = new StringBuilder("|");
        for (int i = 0; i < widths.length; i++) {
            String value = i < row.length ? safe(row[i]) : "";
            sb.append(' ').append(pad(value, widths[i])).append(" |");
        }
        System.out.println(sb);
    }

    private static String separator(int[] widths) {
        StringBuilder sb = new StringBuilder("+");
        for (int width : widths) {
            sb.append("-".repeat(width + 2)).append('+');
        }
        return sb.toString();
    }

    private static String pad(String value, int width) {
        return value + " ".repeat(Math.max(0, width - value.length()));
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static String escape(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
