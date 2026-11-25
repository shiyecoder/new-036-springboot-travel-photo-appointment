package com.travelshot.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.travelshot.common.BizException;
import com.travelshot.common.UserContext;
import com.travelshot.entity.SysFile;
import com.travelshot.mapper.SysFileMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 文件上传：保存到项目根 uploads/<bizType>/yyyyMM/，返回可直接访问的相对地址。
 * 只允许图片与常见文档扩展名，并校验 MIME，避免上传可执行文件。
 */
@Service
public class FileService {

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyyMM");

    private final SysFileMapper fileMapper;

    @Value("${app.upload-dir:../uploads}")
    private String uploadDir;

    public FileService(SysFileMapper fileMapper) {
        this.fileMapper = fileMapper;
    }

    public Map<String, Object> upload(MultipartFile file, String bizType) {
        if (file == null || file.isEmpty()) {
            throw new BizException(400, "请选择要上传的文件");
        }
        String origin = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = origin.contains(".") ? origin.substring(origin.lastIndexOf('.')).toLowerCase() : "";
        if (!ext.matches("\\.(jpg|jpeg|png|webp|gif|bmp)$")) {
            throw new BizException(400, "只允许上传 jpg / png / webp / gif 图片");
        }
        String mime = file.getContentType() == null ? "" : file.getContentType();
        if (!mime.startsWith("image/")) {
            throw new BizException(400, "文件类型不合法：" + mime);
        }
        String type = (bizType == null || bizType.isBlank()) ? "common" : bizType.replaceAll("[^a-zA-Z]", "");
        String month = LocalDate.now().format(MONTH);
        String name = UUID.randomUUID().toString().replace("-", "").substring(0, 16) + ext;
        Path dir = Paths.get(uploadDir).toAbsolutePath().normalize().resolve(type).resolve(month);
        try {
            Files.createDirectories(dir);
            Files.copy(file.getInputStream(), dir.resolve(name), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new BizException(500, "文件保存失败：" + e.getMessage());
        }
        String url = "/uploads/" + type + "/" + month + "/" + name;

        SysFile row = new SysFile();
        row.setBizType(type);
        row.setOriginName(origin);
        row.setStoragePath(url);
        row.setFileSize(file.getSize());
        row.setMimeType(mime);
        row.setUploaderId(UserContext.getOrNull() == null ? null : UserContext.userId());
        row.setCreateTime(LocalDateTime.now());
        fileMapper.insert(row);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("fileId", row.getId());
        out.put("url", url);
        out.put("name", origin);
        return out;
    }

    /** 供业务层复用：按业务类型统计已上传文件数 */
    public long countByBiz(String bizType) {
        return fileMapper.selectCount(Wrappers.<SysFile>lambdaQuery().eq(SysFile::getBizType, bizType));
    }
}
