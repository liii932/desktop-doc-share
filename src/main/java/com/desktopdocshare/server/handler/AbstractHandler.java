package com.desktopdocshare.server.handler;

import com.desktopdocshare.common.protocol.ClientHandlerContext;
import com.desktopdocshare.common.protocol.ICommand;
import com.desktopdocshare.common.protocol.Request;
import com.desktopdocshare.common.protocol.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 命令处理器抽象基类 — extends 场景②
 *
 * 模板方法模式：handle() 定义统一流程（记录日志、异常处理），
 * 子类实现 doHandle() 完成具体业务逻辑。
 */
public abstract class AbstractHandler implements ICommand {
    protected final Logger log = LoggerFactory.getLogger(this.getClass());

    @Override
    public final Response execute(Request request, ClientHandlerContext context) throws Exception {
        log.info("Handling command: {}, seq={}", request.getCommand(), request.getSeq());
        try {
            Response response = this.doHandle(request, context);
            if (response != null) {
                context.writeResponse(response);
            }
            return response;
        } catch (IllegalArgumentException e) {
            log.warn("Invalid argument for {}: {}", request.getCommand(), e.getMessage());
            Response errorResp = Response.error(request, 4001, e.getMessage());
            context.writeResponse(errorResp);
            return errorResp;
        }
    }

    /**
     * 子类实现具体业务逻辑
     * @return Response（null 表示已由子类自行发送，如数据通道）
     */
    protected abstract Response doHandle(Request request, ClientHandlerContext context) throws Exception;
}
