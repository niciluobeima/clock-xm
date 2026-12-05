package com.ruoyi.clock.common;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * 密钥哈希工具：SHA256 → 大写十六进制。
 * 与 SQL Server 的 HASHBYTES('SHA2_256', N'xxx') 转大写结果一致。
 *
 * @author clockcenter
 */
public final class SecretHasher
{
    private static final char[] HEX = "0123456789ABCDEF".toCharArray();

    private static final SecureRandom RANDOM = new SecureRandom();

    private SecretHasher()
    {
    }

    public static String hash(String plain)
    {
        byte[] bytes = sha256(plain.getBytes(StandardCharsets.UTF_8));
        return toUpperHex(bytes);
    }

    /** 恒定时间比较（大小写不敏感，兼容 SQL 端 SHA2 小写输出），防时序攻击。 */
    public static boolean verify(String plain, String expectedHash)
    {
        if (plain == null || expectedHash == null)
        {
            return false;
        }
        byte[] actual = hash(plain).getBytes(StandardCharsets.UTF_8);
        byte[] expected = expectedHash.trim().toUpperCase().getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(actual, expected);
    }

    /** 生成随机密钥（32 位十六进制 = 128bit）。 */
    public static String generateSecret()
    {
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return toUpperHex(bytes);
    }

    private static byte[] sha256(byte[] input)
    {
        try
        {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return md.digest(input);
        }
        catch (NoSuchAlgorithmException e)
        {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    private static String toUpperHex(byte[] bytes)
    {
        char[] out = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++)
        {
            int v = bytes[i] & 0xFF;
            out[i * 2] = HEX[v >>> 4];
            out[i * 2 + 1] = HEX[v & 0x0F];
        }
        return new String(out);
    }
}
