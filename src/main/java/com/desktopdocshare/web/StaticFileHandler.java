package com.desktopdocshare.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * 静态文件处理器 — serve HTML / JS / CSS from classpath resources/web/
 *
 * 访问 http://localhost:8080/ 将返回 index.html。
 */
public class StaticFileHandler implements HttpHandler {

    private static final String WEB_ROOT = "/web/";
    private static final String DEFAULT_PAGE = "index.html";

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (path.equals("/") || path.isEmpty()) {
            path = "/" + DEFAULT_PAGE;
        }

        String resourcePath = WEB_ROOT + path.substring(1); // /web/index.html
        InputStream is = getClass().getResourceAsStream(resourcePath);
        if (is == null) {
            // 回退到内嵌的 index.html
            WebServer.sendHtml(exchange, 200, getDefaultIndexHtml());
            return;
        }

        byte[] bytes = is.readAllBytes();
        is.close();

        String contentType = getContentType(path);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private String getContentType(String path) {
        if (path.endsWith(".html")) return "text/html; charset=utf-8";
        if (path.endsWith(".css")) return "text/css; charset=utf-8";
        if (path.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (path.endsWith(".png")) return "image/png";
        if (path.endsWith(".svg")) return "image/svg+xml";
        if (path.endsWith(".ico")) return "image/x-icon";
        return "application/octet-stream";
    }

    /**
     * 内嵌默认 SPA 页面（当 resources/web/index.html 不存在时使用）
     */
    private String getDefaultIndexHtml() {
        return """
<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>文档共享管理系统 - Web</title>
<style>
*{margin:0;padding:0;box-sizing:border-box}
body{font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;background:#f0f2f5;min-height:100vh}
.header{background:#1a73e8;color:#fff;padding:12px 24px;display:flex;justify-content:space-between;align-items:center}
.header h1{font-size:18px}
.header .user-info{font-size:14px}
.container{max-width:1200px;margin:0 auto;padding:20px}
.card{background:#fff;border-radius:8px;box-shadow:0 1px 3px rgba(0,0,0,0.1);padding:20px;margin-bottom:16px}
.card h2{font-size:16px;margin-bottom:12px;color:#1a73e8}
.login-box{max-width:400px;margin:80px auto}
.login-box input{width:100%;padding:10px;margin:8px 0;border:1px solid #ddd;border-radius:4px;font-size:14px}
.login-box button{width:100%;padding:10px;background:#1a73e8;color:#fff;border:none;border-radius:4px;font-size:14px;cursor:pointer;margin-top:8px}
.login-box button:hover{background:#1557b0}
.login-box .alt-btn{background:#fff;color:#1a73e8;border:1px solid #1a73e8}
.login-box .alt-btn:hover{background:#e8f0fe}
.tabs{display:flex;gap:8px;margin-bottom:16px;flex-wrap:wrap}
.tab{padding:8px 16px;border-radius:20px;cursor:pointer;font-size:14px;border:1px solid #ddd;background:#fff}
.tab.active{background:#1a73e8;color:#fff;border-color:#1a73e8}
table{width:100%;border-collapse:collapse;font-size:14px}
th,td{padding:10px 12px;text-align:left;border-bottom:1px solid #eee}
th{background:#f8f9fa;font-weight:600}
.btn{padding:6px 12px;border-radius:4px;border:none;cursor:pointer;font-size:13px;margin-right:4px}
.btn-primary{background:#1a73e8;color:#fff}
.btn-danger{background:#dc3545;color:#fff}
.btn:hover{opacity:0.85}
.chat-messages{max-height:400px;overflow-y:auto;margin-bottom:12px;padding:8px;background:#f8f9fa;border-radius:4px}
.chat-msg{margin:4px 0;padding:6px 10px;border-radius:8px;max-width:80%;word-wrap:break-word}
.chat-msg.mine{background:#1a73e8;color:#fff;margin-left:auto}
.chat-msg.other{background:#e4e6eb;margin-right:auto}
.chat-msg .sender{font-size:11px;opacity:0.8;margin-bottom:2px}
.chat-input{display:flex;gap:8px}
.chat-input input{flex:1;padding:8px;border:1px solid #ddd;border-radius:4px}
.status{font-size:13px;color:#666;margin-top:8px}
.hidden{display:none!important}
.file-upload-area{border:2px dashed #ddd;border-radius:8px;padding:24px;text-align:center;cursor:pointer;margin-bottom:12px}
.file-upload-area:hover{border-color:#1a73e8}
</style>
</head>
<body>
<div class="header hidden" id="header">
  <h1>文档共享</h1>
  <span class="user-info" id="userDisplay"></span>
</div>
<div class="container">
  <!-- 登录表单 -->
  <div class="card login-box" id="loginBox">
    <h2>登录 / 注册</h2>
    <input type="text" id="loginUser" placeholder="用户名">
    <input type="password" id="loginPass" placeholder="密码（≥6位）">
    <input type="text" id="loginNick" placeholder="昵称（注册需要）">
    <div style="display:flex;gap:8px">
      <button onclick="doLogin()">登录</button>
      <button class="alt-btn" onclick="doRegister()">注册</button>
    </div>
    <div class="status" id="loginStatus"></div>
  </div>
  <!-- 主界面 -->
  <div class="hidden" id="mainUI">
    <div class="card">
      <div class="tabs">
        <div class="tab active" onclick="switchTab('files')">文件管理</div>
        <div class="tab" onclick="switchTab('chat')">聊天</div>
        <div class="tab" onclick="switchTab('upload')">上传</div>
      </div>
    </div>
    <!-- 文件列表 -->
    <div class="card" id="tab-files">
      <h2>文件列表</h2>
      <table><thead><tr><th>ID</th><th>文件名</th><th>大小</th><th>类型</th><th>操作</th></tr></thead><tbody id="fileTableBody"></tbody></table>
      <div class="status" id="fileStatus"></div>
    </div>
    <!-- 上传 -->
    <div class="card hidden" id="tab-upload">
      <h2>上传文件</h2>
      <div class="file-upload-area" onclick="document.getElementById('fileInput').click()">点击选择文件</div>
      <input type="file" id="fileInput" class="hidden" onchange="uploadFile()">
      <div class="status" id="uploadStatus"></div>
    </div>
    <!-- 聊天 -->
    <div class="card hidden" id="tab-chat">
      <h2>聊天</h2>
      <div style="margin-bottom:8px">
        <label>对方用户ID: <input type="number" id="chatPeerId" style="width:80px;padding:4px"></label>
        <button class="btn btn-primary" onclick="loadChatHistory()">加载历史</button>
      </div>
      <div class="chat-messages" id="chatMessages"></div>
      <div class="chat-input">
        <input type="text" id="chatInput" placeholder="输入消息..." onkeydown="if(event.key==='Enter')sendChat()">
        <button class="btn btn-primary" onclick="sendChat()">发送</button>
      </div>
    </div>
  </div>
</div>
<script>
const API = location.protocol === 'file:' ? 'http://localhost:8080' : '';
let token = '', userId = 0, username = '';
function req(method, url, body) {
  const opts = {method, headers:{'Content-Type':'application/json'}};
  if (token) opts.headers['Authorization'] = 'Bearer ' + token;
  if (body) opts.body = JSON.stringify(body);
  return fetch(API + url, opts).then(r => {
    if (!r.ok) throw new Error('HTTP ' + r.status);
    return r.json();
  });
}
function doLogin() {
  const u = document.getElementById('loginUser').value.trim(),
        p = document.getElementById('loginPass').value;
  if (!u || !p) { document.getElementById('loginStatus').textContent='请输入用户名密码'; return; }
  document.getElementById('loginStatus').textContent='登录中...';
  fetch(API + '/api/auth/login', {
    method: 'POST',
    headers: {'Content-Type': 'application/json'},
    body: JSON.stringify({username:u, password:p})
  }).then(r => r.json()).then(d => {
    console.log('login:', d);
    if (d.error) { document.getElementById('loginStatus').textContent = d.error; return; }
    token = d.token; userId = d.user_id; username = d.username;
    document.getElementById('loginBox').classList.add('hidden');
    document.getElementById('header').classList.remove('hidden');
    document.getElementById('mainUI').classList.remove('hidden');
    document.getElementById('userDisplay').textContent = username + ' (ID:' + userId + ')';
    loadFiles();
  }).catch(e => { console.error(e); document.getElementById('loginStatus').textContent='网络错误: '+e.message; });
}
function doRegister() {
  const u = document.getElementById('loginUser').value.trim(),
        p = document.getElementById('loginPass').value,
        n = document.getElementById('loginNick').value.trim() || u;
  if (!u || p.length < 6) { document.getElementById('loginStatus').textContent='密码至少6位'; return; }
  document.getElementById('loginStatus').textContent='注册中...';
  fetch(API + '/api/auth/register', {
    method: 'POST',
    headers: {'Content-Type': 'application/json'},
    body: JSON.stringify({username:u, password:p, nickname:n})
  }).then(r => r.json()).then(d => {
    console.log('register:', d);
    document.getElementById('loginStatus').textContent = d.error || '注册成功，请登录';
  }).catch(e => { console.error(e); document.getElementById('loginStatus').textContent='网络错误: '+e.message; });
}
function doLogout() {
  token = ''; userId = 0; username = '';
  document.getElementById('loginBox').classList.remove('hidden');
  document.getElementById('header').classList.add('hidden');
  document.getElementById('mainUI').classList.add('hidden');
}
function loadFiles() {
  fetch(API + '/api/files/list', {headers: {'Authorization': 'Bearer ' + token}})
    .then(r => {
      if (!r.ok) throw new Error('HTTP ' + r.status);
      return r.json();
    }).then(d => {
    const t = document.getElementById('fileTableBody');
    t.innerHTML = (d.files||[]).map(f =>
      '<tr><td>'+f.id+'</td><td>'+f.filename+'</td><td>'+f.size_display+'</td><td>'+f.file_type+'</td>'+
      '<td><button class="btn btn-primary" onclick="downloadFile('+f.id+',\''+f.filename+'\')">下载</button></td></tr>'
    ).join('');
    document.getElementById('fileStatus').textContent = (d.files||[]).length + ' 个文件';
  }).catch(e => {
    console.error(e);
    document.getElementById('fileStatus').textContent = '文件列表加载失败: ' + e.message;
  });
}
function uploadFile() {
  const file = document.getElementById('fileInput').files[0];
  if (!file) return;
  const reader = new FileReader();
  reader.onload = () => {
    const b64 = reader.result.split(',')[1];
    req('POST','/api/files/upload',{filename:file.name,file_size:file.size,file_type:file.name.split('.').pop(),file_data:b64}).then(d => {
      document.getElementById('uploadStatus').textContent = d.error || '上传成功 ID='+d.file_id;
      loadFiles();
    });
  };
  reader.readAsDataURL(file);
}
function downloadFile(id, name) {
  const a = document.createElement('a'); a.href = API+'/api/files/download?id='+id; a.download = name; a.click();
}
function loadChatHistory() {
  const peer = +document.getElementById('chatPeerId').value;
  if (!peer) return;
  fetch(API + '/api/chat/history?uid1='+userId+'&uid2='+peer+'&limit=50', {headers: {'Authorization': 'Bearer ' + token}})
    .then(r => r.json()).then(d => {
    const div = document.getElementById('chatMessages');
    div.innerHTML = (d.messages||[]).map(m => {
      const cls = m.from_uid === userId ? 'mine' : 'other';
      return '<div class="chat-msg '+cls+'"><div class="sender">'+(m.from_uid===userId?'我':'用户'+m.from_uid)+'</div>'+m.content+'</div>';
    }).join('');
    div.scrollTop = div.scrollHeight;
  });
}
function sendChat() {
  const peer = +document.getElementById('chatPeerId').value;
  const input = document.getElementById('chatInput');
  if (!peer || !input.value.trim()) return;
  req('POST','/api/chat/send',{from_uid:userId,to_uid:peer,content:input.value.trim()}).then(() => {
    input.value = ''; loadChatHistory();
  });
}
function switchTab(t) {
  ['files','chat','upload'].forEach(id => document.getElementById('tab-'+id).classList.add('hidden'));
  document.getElementById('tab-'+t).classList.remove('hidden');
  document.querySelectorAll('.tab').forEach(el => el.classList.remove('active'));
  event.target.classList.add('active');
}
</script>
</body>
</html>
""";
    }
}
