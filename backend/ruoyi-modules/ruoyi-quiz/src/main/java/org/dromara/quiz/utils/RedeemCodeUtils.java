package org.dromara.quiz.utils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * 兑换码工具：生成、哈希、脱敏
 * <p>
 * 明文码 12 位大写字母数字（排除易混淆字符 0/O/1/I）；
 * 落库仅存 SHA-256 十六进制哈希（uk_rc_code_hash），明文只在生成导出时出现一次。
 */
public class RedeemCodeUtils {

    /**
     * 可用字符集（无 0/O/1/I）
     */
    private static final char[] ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();

    /**
     * 明文码长度
     */
    public static final int CODE_LENGTH = 12;

    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * 生成随机兑换码明文
     */
    public static String generate() {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(ALPHABET[RANDOM.nextInt(ALPHABET.length)]);
        }
        return sb.toString();
    }

    /**
     * 计算码的 SHA-256 十六进制哈希（小写，列宽 64）
     */
    public static String hash(String code) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(code.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    sb.append('0');
                }
                sb.append(hex);
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            // JDK 必有 SHA-256，理论上不可达
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

    /**
     * 展示尾号（明文后 4 位，用于管理端列表）
     */
    public static String suffix(String code) {
        return code.substring(code.length() - 4);
    }

    /**
     * 脱敏（保留首 2 位与末 2 位），用于兑换尝试日志
     */
    public static String mask(String code) {
        if (code.length() <= 4) {
            return "****";
        }
        return code.substring(0, 2) + "****" + code.substring(code.length() - 2);
    }
}
