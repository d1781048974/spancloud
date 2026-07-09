package com.clouddrive.cloudspan.util;

import java.security.MessageDigest;

/**
 * 文件工具类：获取后缀、计算MD5
 */
public class FileUtil {

    /** 从文件名提取后缀，如 ".jpg" */
    public static String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf(".")).toLowerCase();
    }

    /** 根据后缀判断文件类型 */
    public static int getFileType(String ext) {
        return switch (ext) {
            case ".jpg", ".jpeg", ".png", ".gif", ".bmp", ".webp" -> 2;
            case ".mp4", ".avi", ".mov", ".mkv", ".flv" -> 3;
            case ".mp3", ".wav", ".flac", ".aac" -> 4;
            case ".doc", ".docx", ".xls", ".xlsx", ".ppt", ".pptx", ".pdf" -> 5;
            case ".txt", ".java", ".py", ".md", ".json", ".xml", ".yml" -> 1;
            default -> 6;
        };
    }

    /** 计算字节数组的 MD5 */
    public static String md5(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(data);
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("MD5计算失败", e);
        }
    }
}