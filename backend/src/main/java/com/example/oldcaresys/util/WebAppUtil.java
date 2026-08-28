package com.example.oldcaresys.util;

/**
 * Spring AI 工具调用预留类。
 *
 * <p>工具调用不属于阶段 24 的基础能力。原来的查询方法尚未完成，继续注册到
 * ChatClient 会导致项目无法编译，因此先保留清晰的扩展入口，后续实现工具权限、
 * 参数校验和返回字段脱敏后再添加 {@code @Tool} 方法。</p>
 */
public final class WebAppUtil {

    private WebAppUtil() {
    }
}
