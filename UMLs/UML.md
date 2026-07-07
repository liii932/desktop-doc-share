@startuml
!pragma layout smetana
skinparam componentStyle rectangle
skinparam shadowing false
skinparam defaultFontName Microsoft YaHei
skinparam packageStyle rectangle
title 桌面文档共享与管理系统总体结构

actor "桌面用户" as User

package "Swing 客户端" {
  [LoginFrame] as Login
  [MainFrame] as Main
  [FilePanel] as FilePanel
  [SharePanel] as SharePanel
  [ChatPanel] as ChatPanel
  [DesktopPanel] as DesktopPanel
  [ClientService] as ClientService
  [FileUploadWorker / FileDownloadWorker] as Workers
  [ScreenCaptureThread] as Capture
}

package "公共协议与模型 common" {
  [Request / Response] as ReqResp
  [Command] as Command
  [PacketCodec] as Codec
  [User / FileInfo / ShareRecord / Message] as Models
}

package "Socket 服务端" {
  [ServerMain] as ServerMain
  [ClientHandler] as ClientHandler
  [PacketDispatcher] as Dispatcher
  [AuthHandler] as AuthHandler
  [FileHandler] as FileHandler
  [ShareHandler] as ShareHandler
  [ChatHandler] as ChatHandler
  [DesktopHandler] as DesktopHandler
}

package "业务层 Service" {
  [UserServiceImpl] as UserService
  [FileServiceImpl] as FileService
  [ShareServiceImpl] as ShareService
  [FriendServiceImpl] as FriendService
  [ChatServiceImpl] as ChatService
}

package "数据访问层 DAO" {
  [UserDao] as UserDao
  [FileDao] as FileDao
  [ShareDao] as ShareDao
  [FriendDao] as FriendDao
  [ChatDao] as ChatDao
  [CircleDao] as CircleDao
}

database "SQLite\ndata/desktop_share.db" as DB
folder "服务器文件目录\ndata/files" as FileStore

package "内置 Web 入口" {
  [WebServer] as WebServer
  [WebAuthHandler] as WebAuth
  [WebFileHandler] as WebFile
  [WebChatHandler] as WebChat
  [StaticFileHandler] as Static
}

User --> Login
Login --> Main
Main --> FilePanel
Main --> SharePanel
Main --> ChatPanel
Main --> DesktopPanel
FilePanel --> Workers
DesktopPanel --> Capture
FilePanel --> ClientService
SharePanel --> ClientService
ChatPanel --> ClientService
DesktopPanel --> ClientService
ClientService --> Codec
ClientService --> ReqResp
Codec --> ClientHandler : TCP + TLV + JSON
ClientHandler --> Dispatcher
Dispatcher --> AuthHandler
Dispatcher --> FileHandler
Dispatcher --> ShareHandler
Dispatcher --> ChatHandler
Dispatcher --> DesktopHandler
AuthHandler --> UserService
FileHandler --> FileService
ShareHandler --> ShareService
ShareHandler --> FriendService
ChatHandler --> ChatService
DesktopHandler --> ClientHandler : 推送 SCREEN_FRAME
UserService --> UserDao
FileService --> FileDao
ShareService --> ShareDao
FriendService --> FriendDao
ChatService --> ChatDao
UserDao --> DB
FileDao --> DB
ShareDao --> DB
FriendDao --> DB
ChatDao --> DB
CircleDao --> DB
FileService --> FileStore
ServerMain --> WebServer
WebServer --> WebAuth
WebServer --> WebFile
WebServer --> WebChat
WebServer --> Static
WebAuth --> UserService
WebFile --> FileService
WebChat --> ChatService
@enduml