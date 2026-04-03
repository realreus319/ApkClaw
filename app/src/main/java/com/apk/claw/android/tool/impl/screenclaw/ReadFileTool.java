package com.apk.claw.android.tool.impl.screenclaw;

import com.apk.claw.android.ClawApplication;
import com.apk.claw.android.R;
import com.apk.claw.android.tool.BaseTool;
import com.apk.claw.android.tool.ToolParameter;
import com.apk.claw.android.tool.ToolResult;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class ReadFileTool extends BaseTool {

    private static final int MAX_BYTES = 100 * 1024; // 100KB 限制

    @Override
    public String getName() {
        return "read_file";
    }

    @Override
    public String getDisplayName() {
        return "读取文件";
    }

    @Override
    public String getDescriptionEN() {
        return "Read the content of a text file from the device. Returns the file content as a string. " +
               "Binary files are not supported. Maximum file size is 100KB.";
    }

    @Override
    public String getDescriptionCN() {
        return "读取设备上的文本文件内容，返回文件内容字符串。不支持二进制文件。最大文件 100KB。";
    }

    @Override
    public List<ToolParameter> getParameters() {
        return Collections.singletonList(
            new ToolParameter("path", "string", "文件的绝对路径", true)
        );
    }

    @Override
    public ToolResult execute(Map<String, Object> params) {
        String filePath = requireString(params, "path");

        File file = new File(filePath);
        if (!file.exists()) {
            return ToolResult.error("文件不存在: " + filePath);
        }
        if (!file.isFile()) {
            return ToolResult.error("不是文件: " + filePath);
        }
        if (!file.canRead()) {
            return ToolResult.error("文件不可读，请检查权限: " + filePath);
        }
        if (file.length() > MAX_BYTES) {
            return ToolResult.error("文件超过 100KB 限制，请使用更小的文件");
        }

        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            char[] buffer = new char[8192];
            int read;
            while ((read = reader.read(buffer)) != -1) {
                sb.append(buffer, 0, read);
            }
            return ToolResult.success(sb.toString());
        } catch (IOException e) {
            return ToolResult.error("读取文件失败: " + e.getMessage());
        }
    }
}
