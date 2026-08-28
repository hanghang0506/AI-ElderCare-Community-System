package com.example.oldcaresys.aspect;

import com.example.oldcaresys.annotation.OperationLog;
import com.example.oldcaresys.entity.Log;
import com.example.oldcaresys.service.LogService;
import com.example.oldcaresys.util.AudienceUtils;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 操作日志切面：拦截标注了 @OperationLog 的方法，记录操作人、目标 ID、
 * 入参、返回值、耗时和异常，统一输出到 logback。
 */
@Slf4j
@Aspect
@Component
public class LogOperationAspect {

    private final LogService logService;

    @Autowired
    public LogOperationAspect(LogService logService) {
        this.logService = logService;
    }

    /** 反射工具：运行时反查方法参数名，用于 SpEL 的 #id 绑定 */
    private static final ParameterNameDiscoverer PND = new DefaultParameterNameDiscoverer();
    /** SpEL 解析器：把 "#id" 这种字符串解析成真实值 */
    private static final SpelExpressionParser PARSER = new SpelExpressionParser();
    /** Jackson 3：把参数/返回值转成 JSON 字符串 */
    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * 环绕通知：拦截所有标注了 @OperationLog 的方法。
     * "@annotation(op)" 会把注解实例自动传进来，pjp 是"被拦截的方法"的代言人。
     */
    @Around("@annotation(op)")
    public Object log(ProceedingJoinPoint pjp, OperationLog op) throws Throwable {
        Object[] args = pjp.getArgs();
        String method = pjp.getSignature().getDeclaringTypeName() + "." + pjp.getSignature().getName();
        String module = guessModule(pjp);
        String operator = "admin"; // TODO 登录功能完成后从登录上下文获取
        //String operator = AudienceUtils.get().getRealName();
        String traceId = MDC.get("traceId");

        long start = System.currentTimeMillis();
        boolean success = true;
        String errMsg = null;
        String resultJson = null;

        try {
            // 真正执行被拦截的业务方法
            Object result = pjp.proceed();
            if (op.logResult() && result != null) {
                resultJson = toJson(result);
            }
            return result;
        } catch (Throwable e) {
            success = false;
            errMsg = e.getMessage();
            throw e;
        } finally {
            long cost = System.currentTimeMillis() - start;
            String targetId = evalSpEL(op.targetIdEl(), pjp, args);

            Log logRecord = new Log();
            logRecord.setModule(module);
            logRecord.setAction(op.value());
            logRecord.setOperator(operator);
            logRecord.setMethod(method);
            logRecord.setTargetId(targetId);
            logRecord.setArgs(op.logArgs() && args.length > 0 ? toJson(args) : null);
            logRecord.setResult(resultJson);
            logRecord.setSuccess(success ? 1 : 0);
            logRecord.setErrMsg(errMsg);
            logRecord.setCostMs((int) cost);
            logRecord.setCreateTime(LocalDateTime.now());
            logService.asyncSave(logRecord);

            StringBuilder sb = new StringBuilder();
            sb.append("操作日志 | time=").append(LocalDateTime.now().format(TIME_FORMATTER))
              .append(" | traceId=").append(traceId)
              .append(" | module=").append(module)
              .append(" | action=").append(op.value())
              .append(" | operator=").append(operator)
              .append(" | method=").append(method)
              .append(" | success=").append(success);
            if (targetId != null) {
                sb.append(" | targetId=").append(targetId);
            }
            if (op.logArgs() && args.length > 0) {
                sb.append(" | args=").append(toJson(args));
            }
            if (resultJson != null) {
                sb.append(" | result=").append(resultJson);
            }
            if (!success) {
                sb.append(" | error=").append(errMsg);
            }
            sb.append(" | cost=").append(cost).append("ms");

            if (success) {
                log.info(sb.toString());
            } else {
                log.error(sb.toString());
            }
        }
    }

    /** 根据被拦截的 Controller 类名猜模块，后续可以改成注解上的 module 属性 */
    private String guessModule(ProceedingJoinPoint pjp) {
        String name = pjp.getSignature().getDeclaringTypeName();
        if (name.contains("User")) {
            return "user";
        }
        if (name.contains("Member")) {
            return "member";
        }
        if (name.contains("Health")) {
            return "health";
        }
        if (name.contains("Activity")) {
            return "activity";
        }
        if (name.contains("Appointment")) {
            return "appointment";
        }
        if (name.contains("Message")) {
            return "message";
        }
        if (name.contains("Config")) {
            return "config";
        }
        return "other";
    }

    /** 解析 #id、#user.id 这类 SpEL 表达式 */
    private String evalSpEL(String el, ProceedingJoinPoint pjp, Object[] args) {
        if (el == null || el.isBlank()) {
            return null;
        }
        try {
            MethodSignature ms = (MethodSignature) pjp.getSignature();
            Method method = ms.getMethod();
            String[] names = PND.getParameterNames(method);
            EvaluationContext ctx = new StandardEvaluationContext();
            if (names != null) {
                for (int i = 0; i < names.length; i++) {
                    ctx.setVariable(names[i], args[i]);
                }
            }
            Object value = PARSER.parseExpression(el).getValue(ctx);
            return value == null ? null : value.toString();
        } catch (Exception e) {
            return null;
        }
    }

    /** 对象转 JSON，转不了就降级成 toString，保证日志写入不炸 */
    private String toJson(Object obj) {
        try {
            return JSON_MAPPER.writeValueAsString(obj);
        } catch (Exception e) {
            return String.valueOf(obj);
        }
    }
}
