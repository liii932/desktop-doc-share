package com.desktopdocshare.common.protocol;

/**
 * 命令处理器接口 — 命令模式（implements 场景⑤）
 *
 * 每个命令对应一个实现类，由 PacketDispatcher 根据 command 名称路由。
 */
public interface ICommand {
    /**
     * 执行命令
     * @param request 客户端请求
     * @param handler 当前客户端连接（用于回写响应、获取 session 等）
     * @return 响应（null 表示无需回复，如数据通道传输中）
     */
    Response execute(Request request, ClientHandlerContext handler) throws Exception;

    /** 返回该处理器对应的命令名 */
    String getCommandName();
}
