package com.clouddrive.cloudspan.controller;

import com.clouddrive.cloudspan.common.Result;
import com.clouddrive.cloudspan.entity.FileEntity;
import com.clouddrive.cloudspan.service.FileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/file")
public class FileController {

    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    /**
     * 获取文件列表
     * GET /api/file/list?parentId=1
     */
    @GetMapping("/list")
    public Result<?> listFiles(HttpServletRequest request,
                               @RequestParam(required = false) Long parentId) {
        Long userId = (Long) request.getAttribute("userId");
        List<FileEntity> list = fileService.listFiles(userId, parentId);
        return Result.ok(list);
    }

    /**
     * 新建文件夹
     * POST /api/file/folder
     * Body: { "parentId": null, "folderName": "我的文档" }
     */
    @PostMapping("/folder")
    public Result<?> createFolder(HttpServletRequest request,
                                  @RequestBody Map<String, Object> body) {
        Long userId = (Long) request.getAttribute("userId");
        Long parentId = body.get("parentId") != null ? Long.valueOf(body.get("parentId").toString()) : null;
        String folderName = (String) body.get("folderName");

        if (folderName == null || folderName.isBlank()) {
            return Result.fail(400, "文件夹名不能为空");
        }

        FileEntity folder = fileService.createFolder(userId, parentId, folderName);
        if (folder == null) {
            return Result.fail(409, "同名文件夹已存在");
        }
        return Result.ok(folder);
    }

    /**
     * 重命名
     * PUT /api/file/{id}/rename
     * Body: { "newName": "新名字" }
     */
    @PutMapping("/{id}/rename")
    public Result<?> rename(HttpServletRequest request,
                            @PathVariable Long id,
                            @RequestBody Map<String, String> body) {
        Long userId = (Long) request.getAttribute("userId");
        String newName = body.get("newName");

        if (newName == null || newName.isBlank()) {
            return Result.fail(400, "名称不能为空");
        }

        boolean ok = fileService.rename(id, userId, newName);
        return ok ? Result.ok("重命名成功") : Result.fail(403, "操作失败");
    }

    /**
     * 删除（移到回收站）
     * DELETE /api/file/{id}
     */
    @DeleteMapping("/{id}")
    public Result<?> delete(HttpServletRequest request, @PathVariable Long id) {
        Long userId = (Long) request.getAttribute("userId");
        boolean ok = fileService.deleteToRecycle(id, userId);
        return ok ? Result.ok("已移到回收站") : Result.fail(403, "操作失败");
    }

    /**
     * 上传文件
     * POST /api/file/upload
     * Form-data: file=选文件, parentId=父文件夹ID(可选)
     */
    @PostMapping("/upload")
    public Result<?> upload(HttpServletRequest request,
                            @RequestParam("file") MultipartFile file,
                            @RequestParam(required = false) Long parentId) {
        Long userId = (Long) request.getAttribute("userId");

        if (file.isEmpty()) {
            return Result.fail(400, "文件为空");
        }

        try {
            String storageDir = "E:/cloud/storage/" + userId;
            FileEntity saved = fileService.uploadFile(
                    userId, parentId, file.getOriginalFilename(),
                    file.getBytes(), storageDir);
            return Result.ok(saved.getFileName() + " 上传成功");
        } catch (Exception e) {
            return Result.fail(500, "上传失败：" + e.getMessage());
        }
    }

    /**
     * 预览文件
     * GET /api/file/{id}/preview
     */
    @GetMapping("/{id}/preview")
    public Result<?> preview(HttpServletRequest request, @PathVariable Long id) {
        Long userId = (Long) request.getAttribute("userId");
        try {
            Map<String, Object> preview = fileService.previewFile(id, userId);
            return Result.ok(preview);
        } catch (IllegalArgumentException e) {
            return Result.fail(403, e.getMessage());
        } catch (Exception e) {
            return Result.fail(500, "预览失败：" + e.getMessage());
        }
    }

    /**
     * 文件流（图片直接显示、视频音频播放、其他触发下载）
     * GET /api/file/{id}/stream
     */
    @GetMapping("/{id}/stream")
    public void stream(HttpServletRequest request,
                       @PathVariable Long id,
                       HttpServletResponse response) {
        Long userId = (Long) request.getAttribute("userId");
        try {
            FileEntity file = fileService.getFileById(id, userId);
            if (file == null || file.getIsDir() == 1) {
                response.setStatus(404);
                return;
            }

            byte[] data = fileService.downloadFile(id, userId);

            // 根据文件类型设置响应头
            String contentType = switch (file.getFileExt()) {
                case ".jpg", ".jpeg" -> "image/jpeg";
                case ".png" -> "image/png";
                case ".gif" -> "image/gif";
                case ".mp4" -> "video/mp4";
                case ".mp3" -> "audio/mpeg";
                case ".pdf" -> "application/pdf";
                default -> "application/octet-stream";
            };

            response.setContentType(contentType);
            response.setHeader("Content-Disposition",
                    "inline; filename=\"" + file.getFileName() + "\"");
            response.getOutputStream().write(data);
            response.getOutputStream().flush();

        } catch (Exception e) {
            response.setStatus(500);
        }
    }

    /**
     * 回收站列表
     * GET /api/recycle/list
     */
    @GetMapping("/recycle/list")
    public Result<?> recycleList(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        List<FileEntity> list = fileService.listRecycle(userId);
        return Result.ok(list);
    }

    /**
     * 恢复文件
     * PUT /api/recycle/{id}/restore
     */
    @PutMapping("/recycle/{id}/restore")
    public Result<?> restore(HttpServletRequest request, @PathVariable Long id) {
        Long userId = (Long) request.getAttribute("userId");
        boolean ok = fileService.restore(id, userId);
        return ok ? Result.ok("已恢复") : Result.fail(403, "操作失败");
    }

    /**
     * 永久删除
     * DELETE /api/recycle/{id}
     */
    @DeleteMapping("/recycle/{id}/permanent")
    public Result<?> permanentDelete(HttpServletRequest request, @PathVariable Long id) {
        Long userId = (Long) request.getAttribute("userId");
        boolean ok = fileService.permanentDelete(id, userId);
        return ok ? Result.ok("已永久删除") : Result.fail(403, "操作失败");
    }
}
