package com.ruoyi.clock.license;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 软件授权：从 license.key（AES 加密的到期日期）判断是否可用。
 *
 * <ul>
 *   <li>文件缺失 / 解密失败 → 视为未授权</li>
 *   <li>到期后仍给予 graceDays 天宽限期（仅提示，不锁）</li>
 *   <li>续期时先校验密钥有效（能解密且是未来时间）再写文件，避免写入垃圾数据把站点锁死</li>
 * </ul>
 */
@Service
public class LicenseService
{
    private static final Logger log = LoggerFactory.getLogger(LicenseService.class);
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Path keyFile;
    private final int graceDays;

    private volatile LocalDateTime cachedDeadline;
    private volatile long cachedMtime = -1L;

    public LicenseService(@Value("${clock.license.file:license.key}") String file,
                          @Value("${clock.license.grace-days:7}") int graceDays)
    {
        this.keyFile = Paths.get(file).toAbsolutePath().normalize();
        this.graceDays = Math.max(0, graceDays);
        log.info("[license] key file = {}, graceDays = {}, exists = {}",
                this.keyFile, this.graceDays, Files.exists(this.keyFile));
    }

    /** 读取到期时间；无文件或解密失败返回 null */
    public LocalDateTime getDeadline()
    {
        try
        {
            if (!Files.exists(keyFile))
            {
                return null;
            }
            long mtime = Files.getLastModifiedTime(keyFile).toMillis();
            if (mtime == cachedMtime)
            {
                return cachedDeadline;
            }
            String b64 = new String(Files.readAllBytes(keyFile), StandardCharsets.US_ASCII).trim();
            String plain = LicenseCrypto.decrypt(b64);
            LocalDateTime dt = null;
            if (plain != null)
            {
                try
                {
                    dt = LocalDateTime.parse(plain.trim(), FMT);
                }
                catch (Exception ignored)
                {
                    log.warn("[license] decrypted but not a valid date: {}", plain);
                }
            }
            cachedMtime = mtime;
            cachedDeadline = dt;
            return dt;
        }
        catch (Exception e)
        {
            log.warn("[license] read failed: {}", e.getMessage());
            return null;
        }
    }

    /** 授权有效（未到期） */
    public boolean isValid()
    {
        LocalDateTime d = getDeadline();
        return d != null && LocalDateTime.now().isBefore(d);
    }

    /** 已到期但仍在宽限期 */
    public boolean inGrace()
    {
        LocalDateTime d = getDeadline();
        if (d == null)
        {
            return false;
        }
        LocalDateTime now = LocalDateTime.now();
        return !now.isBefore(d) && now.isBefore(d.plusDays(graceDays));
    }

    /**
     * 续期：校验通过才写文件。
     *
     * @return null 表示成功，否则返回错误信息
     */
    public String renew(String key)
    {
        if (key == null || key.trim().isEmpty())
        {
            return "密钥不能为空";
        }
        String plain = LicenseCrypto.decrypt(key.trim());
        if (plain == null)
        {
            return "密钥无效（无法解密）";
        }
        LocalDateTime dt;
        try
        {
            dt = LocalDateTime.parse(plain.trim(), FMT);
        }
        catch (Exception e)
        {
            return "密钥内容不是合法日期";
        }
        if (!dt.isAfter(LocalDateTime.now()))
        {
            return "该密钥的到期时间已过，请使用新的密钥";
        }
        try
        {
            Path parent = keyFile.getParent();
            if (parent != null && !Files.exists(parent))
            {
                Files.createDirectories(parent);
            }
            Files.write(keyFile, (key.trim() + "\n").getBytes(StandardCharsets.US_ASCII),
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            // 让下次校验重新读文件（文件已实际更新）
            cachedMtime = -1L;
            cachedDeadline = dt;
            log.info("[license] renewed until {}", dt);
            return null;
        }
        catch (Exception e)
        {
            log.warn("[license] renew failed: {}", e.getMessage());
            return "写入授权文件失败：" + e.getMessage();
        }
    }

    public Path getKeyFile()
    {
        return keyFile;
    }

    public int getGraceDays()
    {
        return graceDays;
    }
}
