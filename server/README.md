# 飞机大战 服务端（实验五）

独立的 Java 项目（不依赖 Android），同时提供两个服务：

| 服务 | 协议 | 端口 | 作用 |
|---|---|---|---|
| 联机对战 | TCP Socket 长连接 | 8888 | 配对、转发分数、结算裁决 |
| 云排行榜 | HTTP 请求—响应 | 8080 | 上传成绩、查询榜单（数据存 SQLite） |

## 运行

需要 JDK 11 及以上。在 `server/` 目录下：

```
gradlew.bat run            # Windows
./gradlew run              # macOS / Linux
```

可选参数（对战端口、HTTP 端口、数据库文件）：

```
gradlew.bat run --args="8888 8080 ranks.db"
```

云排行榜的数据保存在运行目录下的 `ranks.db`（SQLite 文件），重启服务端数据不丢；删掉这个文件就等于清空榜单。

## 手机端怎么连

在游戏开始页的「服务器地址」里填：

| 手机 | 填什么 |
|---|---|
| Android 模拟器（电脑上开） | `10.0.2.2`（模拟器里的 localhost 指的是模拟器自己，`10.0.2.2` 才是宿主电脑） |
| 真机，和电脑在同一个 WiFi | 电脑的局域网 IP（`ipconfig` 查看）；电脑防火墙要放行 8888 和 8080 端口 |
| 云服务器 | 服务器公网 IP；安全组放行 8888 和 8080 |

只改地址，协议和代码都不用变。

## 联机对战协议

一行一条 JSON（以换行作为一条消息的边界，`println` 发、`readLine` 收，解决 TCP 没有消息边界的问题）。

客户端 → 服务端

| 报文 | 含义 |
|---|---|
| `{"type":"JOIN","name":"玩家名"}` | 加入匹配 |
| `{"type":"SCORE","score":350}` | 我的分数变化了 |
| `{"type":"DEAD","score":350}` | 我阵亡了（最终分数） |

服务端 → 客户端

| 报文 | 含义 |
|---|---|
| `{"type":"WAITING"}` | 已加入，等待对手 |
| `{"type":"START","opponent":"对手名"}` | 凑齐两人，开局 |
| `{"type":"OPPONENT_SCORE","score":120}` | 对手分数更新 |
| `{"type":"OPPONENT_DEAD","score":120}` | 对手阵亡 |
| `{"type":"OPPONENT_LEFT","score":120}` | 对手断线（按阵亡处理） |
| `{"type":"RESULT","myScore":350,"oppScore":120,"result":"WIN"}` | 双方都阵亡，最终结果（`WIN` / `LOSE` / `DRAW`） |

流程：双方 `JOIN` → 服务端配齐两人后给双方发 `START` → 游戏中互相转发 `SCORE` → 双方都 `DEAD`（或断线）后发 `RESULT` 并关闭连接。多个房间可以同时进行，互不干扰。

## 云排行榜接口

`POST /api/ranks` 上传成绩

```
请求体  {"name":"张三","score":980,"difficulty":"EASY"}
成功    {"code":200}
失败    {"code":400,"msg":"..."}    名字为空或超过 20 字、分数不合法、难度不是 EASY/NORMAL/HARD
```

`GET /api/ranks?difficulty=EASY&limit=20` 查询榜单，按分数从高到低（同分先上榜的在前）

```
响应    [{"name":"张三","score":980,"difficulty":"EASY","time":"12-16 18:30"}, ...]
```

`difficulty` 不带表示所有难度；`limit` 默认 20、最大 100；`time` 由服务端生成。其他请求方法返回 405。

可以直接用命令行验证：

```
curl -X POST -H "Content-Type: application/json" -d "{\"name\":\"test\",\"score\":100,\"difficulty\":\"EASY\"}" http://127.0.0.1:8080/api/ranks
curl "http://127.0.0.1:8080/api/ranks?difficulty=EASY"
```
