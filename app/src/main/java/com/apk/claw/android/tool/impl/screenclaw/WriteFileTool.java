package com.apk.claw.android.tool.impl.screenclaw;

import com.apk.claw.android.tool.BaseTool;
import com.apk.claw.android.tool.ToolParameter;
import com.apk.claw.android.tool.ToolResult;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class WriteFileTool extends BaseTool {

    private static final int MAX_BYTES = 500 * 1024; // 500KB 限制

    @Override
    public String getName() {
        return "write_file";
    }

    @Override
    public String getDisplayName() {
        return "写入文件";
    }

    @Override
    public String getDescriptionEN() {
        return "Write content to a file on the device. Creates parent directories if they don't exist. " +
               "Maximum content size is 500KB.";
    }

    @Override
    public String getDescriptionCN() {
        return "将内容写入设备文件。如果父目录不存在则自动创建。最大内容 500KB。";
    }

    @Override
    public List<ToolParameter> getParameters() {
        return Arrays.asList(
            new ToolParameter("path", "string", "文件的绝对路径", true),
            new ToolParameter("content", "string", "要写入的内容", true)
        );
    }

    @Override
    public ToolResult execute(Map<String, Object> params) {
        String filePath = requireString(params, "path");
        String content = requireString(params, "content");

        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_BYTES) {
            return ToolResult.error("内容超过 500KB 限制");
        }

        File file = new File(filePath);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            if (!parent.mkdirs()) {
                return ToolResult.error("无法创建父目录: " + parent.getAbsolutePath());
            }
        }

        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(bytes);
            return ToolResult.success("文件已写入: " + filePath + " (" + bytes.length + " bytes)");
        } catch (IOException e) {
            return ToolResult.error("写入文件失败: " + e.getMessage());
        }
    }
}
