package com.desktopdocshare.server.core;

import com.desktopdocshare.common.protocol.ClientHandlerContext;
import com.desktopdocshare.common.protocol.ICommand;
import com.desktopdocshare.common.protocol.Request;
import com.desktopdocshare.common.protocol.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 数据包分发器 — 根据 command 名称路由到对应 ICommand 处理器
 */
public class PacketDispatcher {
    private static final Logger log = LoggerFactory.getLogger(PacketDispatcher.class);

    private final Map<String, ICommand> handlers = new ConcurrentHashMap<>();
    private final SessionManager sessionManager;

    public PacketDispatcher(SessionManager sessionManager) {
        this.sessionManager = sessionManager;
    }

    /** 注册命令处理器（单一命令名） */
    public void register(ICommand handler) {
        this.handlers.put(handler.getCommandName(), handler);
        log.info("Registered handler: {} -> {}", handler.getCommandName(), handler.getClass().getSimpleName());
    }

    /** 为多个命令名注册同一处理器 */
    public void register(String[] commandNames, ICommand handler) {
        for (String name : commandNames) {
            this.handlers.put(name, handler);
        }
        log.info("Registered handler: {} commands -> {}", commandNames.length, handler.getClass().getSimpleName());
    }

    /** 分发请求到对应处理器 */
    public void dispatch(Request request, ClientHandlerContext context) throws Exception {
        ICommand handler = this.handlers.get(request.getCommand());
        if (handler == null) {
            log.warn("No handler for command: {}", request.getCommand());
            context.writeResponse(Response.error(request, 4000, "未知命令: " + request.getCommand()));
            return;
        }
        handler.execute(request, context);
    }
}
