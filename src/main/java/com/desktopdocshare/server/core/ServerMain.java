package com.desktopdocshare.server.core;

import com.desktopdocshare.server.dao.*;
import com.desktopdocshare.server.handler.*;
import com.desktopdocshare.server.service.*;
import com.desktopdocshare.common.protocol.ClientHandlerContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 服务端入口
 */
public class ServerMain {
    private static final Logger log = LoggerFactory.getLogger(ServerMain.class);

    private final int port;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private ServerSocket serverSocket;
    private ExecutorService threadPool;
    private Connection dbConnection;

    // 全局可访问的组件
    private IUserService userService;
    private IFriendService friendService;
    private IFileService fileService;
    private IShareService shareService;
    private IChatService chatService;
    private DesktopHandler desktopHandler;
    private com.desktopdocshare.web.WebServer webServer;
    private SessionManager sessionManager;
    private PacketDispatcher dispatcher;

    /** 在线用户映射（userId → ClientHandlerContext），供 ChatHandler 推送消息使用 */
    private final Map<Integer, ClientHandlerContext> onlineUsers = new ConcurrentHashMap<>();

    public ServerMain(int port) {
        this.port = port;
    }

    public void start() throws Exception {
        log.info("Starting server on port {}...", this.port);

        // 1. 初始化数据库
        this.dbConnection = initDatabase();
        log.info("Database initialized");

        // 2. 创建 DAO
        UserDao userDao = new UserDao(this.dbConnection);
        FriendDao friendDao = new FriendDao(this.dbConnection);
        FileDao fileDao = new FileDao(this.dbConnection);
        ShareDao shareDao = new ShareDao(this.dbConnection);
        ChatDao chatDao = new ChatDao(this.dbConnection);

        // 3. 创建 Service
        this.userService = new UserServiceImpl(userDao);
        this.friendService = new FriendServiceImpl(friendDao);
        this.fileService = new com.desktopdocshare.server.service.FileServiceImpl(fileDao, "data/files");
        this.shareService = new ShareServiceImpl(shareDao);
        this.chatService = new ChatServiceImpl(chatDao);

        // 4. 创建会话管理
        this.sessionManager = new SessionManager();

        // 5. 创建命令分发器 + 注册 Handler
        this.dispatcher = new PacketDispatcher(this.sessionManager);
        this.dispatcher.register(new String[]{"REGISTER", "LOGIN", "LOGOUT", "HEARTBEAT"},
                                 new AuthHandler(this.userService, this.sessionManager));
        this.dispatcher.register(new String[]{"FILE_LIST", "FILE_UPLOAD_REQ", "FILE_UPLOAD_CHUNK",
                                              "FILE_UPLOAD_DONE", "FILE_DOWNLOAD_REQ",
                                              "FILE_DOWNLOAD_CHUNK", "FILE_DELETE"},
                                 new FileHandler(this.fileService));
        this.dispatcher.register(new String[]{"SHARE_CREATE", "SHARE_REVOKE", "SHARE_LIST",
                                              "FRIEND_ADD", "FRIEND_REMOVE", "FRIEND_LIST"},
                                 new ShareHandler(this.shareService, this.friendService));
        this.dispatcher.register(new String[]{"CHAT_SEND", "CHAT_HISTORY"},
                                 new ChatHandler(this.chatService, this.sessionManager, this.onlineUsers));
        this.desktopHandler = new DesktopHandler(this.onlineUsers);
        this.dispatcher.register(new String[]{"SCREEN_START", "SCREEN_STOP", "SCREEN_WATCH", "SCREEN_UNWATCH"},
                                 this.desktopHandler);

        // 6. 启动 Web 服务
        try {
            this.webServer = new com.desktopdocshare.web.WebServer(8080, this);
            this.webServer.start();
        } catch (Exception e) {
            log.warn("Web server could not start: {}", e.getMessage());
        }

        // 7. 创建线程池
        this.threadPool = Executors.newCachedThreadPool();

        // 8. 启动监听
        this.serverSocket = new ServerSocket(this.port);
        this.running.set(true);
        log.info("Server started on port {}, waiting for connections...", this.port);

        while (this.running.get()) {
            try {
                Socket clientSocket = this.serverSocket.accept();
                log.info("New connection: {}", clientSocket.getRemoteSocketAddress());
                ClientHandler handler = new ClientHandler(clientSocket, this);
                this.threadPool.execute(handler);
            } catch (IOException e) {
                if (this.running.get()) {
                    log.error("Accept error", e);
                }
            }
        }
    }

    public void stop() {
        this.running.set(false);
        if (this.webServer != null) this.webServer.stop();
        try { if (this.serverSocket != null) this.serverSocket.close(); } catch (IOException e) { /* ignore */ }
        if (this.threadPool != null) this.threadPool.shutdownNow();
        try { if (this.dbConnection != null) this.dbConnection.close(); } catch (Exception e) { /* ignore */ }
        log.info("Server stopped");
    }

    // ==================== getters ====================

    public IUserService getUserService() { return this.userService; }
    public IFriendService getFriendService() { return this.friendService; }
    public IFileService getFileService() { return this.fileService; }
    public IChatService getChatService() { return this.chatService; }
    public SessionManager getSessionManager() { return this.sessionManager; }
    public Map<Integer, ClientHandlerContext> getOnlineUsers() { return this.onlineUsers; }
    public IShareService getShareService() { return this.shareService; }
    public PacketDispatcher getDispatcher() { return this.dispatcher; }

    // ==================== 内部方法 ====================

    private Connection initDatabase() throws Exception {
        // 数据目录
        File dataDir = new File("data");
        if (!dataDir.exists()) dataDir.mkdirs();

        // 删除旧数据库文件以确保全新启动
        File dbFile = new File("data/desktop_share.db");
        if (dbFile.exists()) dbFile.delete();
        boolean isNew = true;

        Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
        conn.setAutoCommit(true);

        if (isNew) {
            log.info("Creating new database: {}", dbFile.getAbsolutePath());
            executeSchemaFromClasspath(conn);
        }
        return conn;
    }

    private void executeSchemaFromClasspath(Connection conn) throws Exception {
        URL url = getClass().getClassLoader().getResource("db/schema.sql");
        if (url == null) {
            log.warn("schema.sql not found, skipping schema creation");
            return;
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(url.openStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("--")) continue;
                // 去掉内联注释
                int commentIdx = line.indexOf("--");
                if (commentIdx >= 0) line = line.substring(0, commentIdx).trim();
                if (line.isEmpty()) continue;
                sb.append(line).append("\n");
            }
        }
        try (Statement stmt = conn.createStatement()) {
            String[] statements = sb.toString().split(";");
            for (String s : statements) {
                s = s.trim();
                if (s.isEmpty()) continue;
                stmt.executeUpdate(s);
            }
        }
        log.info("Database schema created");
    }

    // ==================== main ====================

    public static void main(String[] args) {
        int port = 8888;
        if (args.length > 0) {
            port = Integer.parseInt(args[0]);
        }
        try {
            new ServerMain(port).start();
        } catch (Exception e) {
            log.error("Failed to start server", e);
            System.exit(1);
        }
    }
}
