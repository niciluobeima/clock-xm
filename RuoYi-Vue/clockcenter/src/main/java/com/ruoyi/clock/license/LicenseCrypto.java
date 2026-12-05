package com.ruoyi.clock.license;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 授权密钥加解密：AES-128-CBC + PKCS5Padding + Base64（无换行）。
 *
 * <p>必须与开发侧工具 tools/license_tool.py 的 KEY/IV/模式完全一致，
 * 否则生成的密钥串在本系统内无法解密。任一端改动都要同步另一端。</p>
 */
public final class LicenseCrypto
{
    /** 16 字节密钥（AES-128） */
    private static final byte[] KEY = "ClockLic2026AESK".getBytes(StandardCharsets.UTF_8);
    /** 16 字节初始向量 */
    private static final byte[] IV = "ClockLic2026IV!!".getBytes(StandardCharsets.UTF_8);
    private static final String TRANSFORM = "AES/CBC/PKCS5Padding";

    private LicenseCrypto()
    {
    }

    /** 明文 → Base64 密钥串。日期格式固定 yyyy-MM-dd HH:mm:ss */
    public static String encrypt(String plain)
    {
        try
        {
            Cipher c = Cipher.getInstance(TRANSFORM);
            c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(KEY, "AES"), new IvParameterSpec(IV));
            byte[] out = c.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(out);
        }
        catch (Exception e)
        {
            throw new IllegalStateException("license encrypt failed", e);
        }
    }

    /** Base64 密钥串 → 明文日期；解密失败返回 null（视为密钥无效） */
    public static String decrypt(String b64)
    {
        if (b64 == null || b64.trim().isEmpty())
        {
            return null;
        }
        try
        {
            Cipher c = Cipher.getInstance(TRANSFORM);
            c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(KEY, "AES"), new IvParameterSpec(IV));
            byte[] out = c.doFinal(Base64.getDecoder().decode(b64.trim()));
            return new String(out, StandardCharsets.UTF_8);
        }
        catch (Exception e)
        {
            return null;
        }
    }
}
