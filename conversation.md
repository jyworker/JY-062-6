# 反作弊检测引擎构建 — 对话记录

## 用户需求

构建反作弊检测引擎，通过分析出牌时间间隔分布、叫分策略与手牌强度的相关性、胜率异常波动等维度建立风控模型，对可疑行为自动标记并生成详细检测报告，支持白名单与人工复核。

## 项目背景

项目为一个斗地主（DDZ）卡牌游戏，基于 Java 8 + Maven 构建，使用 FastJSON 进行 JSON 序列化，Hutool 作为工具库。原有代码结构：

- `com.ddz.common` — 公共模型（Card、Player、Message、MessageType）
- `com.ddz.server` — 服务端（GameRoom、GameServer、ClientHandler、CardLogic）
- `com.ddz.client` — 客户端（GameClient、UIRenderer）

## 实现方案

### 新增包 `com.ddz.anticheat`（8个文件）

#### 1. BehaviorRecord.java — 行为记录数据模型

存储每位玩家的三大类行为数据：

- **ActionEvent**：操作事件（出牌/过牌），记录时间戳
- **BidEvent**：叫分事件，记录叫分分数与手牌强度评分
- **GameOutcome**：游戏结果，记录胜负、身份、分数变化
- **playIntervals**：出牌时间间隔列表，自动计算相邻出牌的时间差

#### 2. HandStrengthEvaluator.java — 手牌强度评估器

基于以下因素计算 0-50 分的手牌强度评分：

- 火箭（双王）：+10分
- 大王/小王：+6/+4分
- 炸弹（4张相同）：每枚+8分，额外+3分
- 三条：+4分
- 对子：+1分
- 大牌加成：A+3, K+2, Q+1
- 组合加成：≥3对+2, ≥2三条+2

输出强度等级：极弱(0-5)、弱(6-11)、中等(12-19)、强(20-29)、极强(30-50)

#### 3. TimingAnalyzer.java — 出牌时间间隔分析器

检测四项时间维度指标：

| 指标 | 阈值 | 风险含义 |
|------|------|----------|
| 变异系数(CV) | < 0.15 | 出牌间隔过于规律，机器人特征 |
| 快速出牌比例 | > 50%（间隔<800ms） | 自动化脚本特征 |
| 平均间隔 | < 1500ms | 非正常人类速度 |
| 超时比例 | > 80%（间隔>60s） | 挂机或代理操作 |

最少需要 5 个样本才进行分析。

#### 4. BiddingAnalyzer.java — 叫分策略与手牌强度相关性分析器

基于皮尔逊相关系数（Pearson Correlation）分析叫分行为：

- **过度正相关**（r > 0.9）：叫分与手牌强度高度一致，可能存在透视或信息泄露
- **异常负相关**（r < -0.7）：叫分与手牌强度反向，可能存在故意输牌或串通
- **无差别叫分**：总是叫最高分比例>70% 或 从不叫分比例>80%
- **决策不一致**：强牌不叫/弱牌高分的矛盾决策比例>40%

最少需要 3 个叫分样本。

#### 5. WinRateAnalyzer.java — 胜率异常波动分析器

多层次胜率分析：

- **Z-score 检验**：以期望胜率 33.3%（3人游戏）为基准，Z > 2.5 为统计显著异常
- **滑动窗口分析**（10场）：窗口内最高胜率 ≥ 90% 即标记短期作弊
- **胜率波动**：最高与最低滑动胜率差 > 70% 标记间歇性作弊
- **角色分离**：地主胜率 > 75%（正常约50%）、农民胜率 > 80% 分别标记

最少需要 5 场游戏结果。

#### 6. RiskModel.java — 风控评分模型

加权聚合各维度评分：

```
综合评分 = 时间维度 × 35% + 叫分维度 × 35% + 胜率维度 × 30%
```

- **交叉加重机制**：≥2个维度同时达到中风险水平时，综合分 ×1.3
- **风险分级**：正常(0-15)、低风险(15-40)、中风险(40-70)、高风险(70-100)
- 所有阈值和权重均可配置

#### 7. DetectionReport.java — 检测报告数据模型

报告结构：

```
╔══════════════════════════════════════════════════╗
║           反作弊检测报告                          ║
╚══════════════════════════════════════════════════╝

报告编号 / 生成时间 / 玩家信息

风险评估总览：
  综合风险评分 / 风险等级 / 复核状态

各维度分析详情：
  【出牌时间间隔分析】维度评分 / 风险等级 / 发现项
  【叫分策略与手牌强度相关性分析】...
  【胜率异常波动分析】...

处理建议：根据风险等级自动生成

人工复核记录：复核人 / 复核时间 / 复核结果 / 复核意见
```

复核状态枚举：`PENDING`（待复核）、`APPROVED`（确认可疑）、`REJECTED`（排除嫌疑）、`WHITELISTED`（加入白名单）

#### 8. WhitelistManager.java — 白名单管理器

- 白名单玩家跳过所有检测
- 支持文件持久化（`whitelist.dat`），格式为每行一个玩家ID
- 文件支持 `#` 开头的注释行
- 使用 `ConcurrentHashMap` 保证线程安全

#### 9. AntiCheatEngine.java — 反作弊引擎主类

单例模式，协调所有分析器：

- **数据采集**：`registerPlayer`、`recordPlayAction`、`recordPassAction`、`recordBidAction`、`recordGameOutcome`
- **自动检测**：每局结束时自动触发 `checkAndFlag()`，综合评分超阈值（默认40）即标记
- **按需分析**：`runFullAnalysis()` 可随时对指定玩家生成完整报告
- **白名单集成**：白名单玩家自动跳过检测
- **人工复核**：`reviewReport()` 支持管理员审批，`WHITELISTED` 状态自动加入白名单
- **查询接口**：获取所有被标记玩家、按风险等级过滤报告、查看历史记录

### 修改文件（4个）

#### MessageType.java

新增三个消息类型：
- `CHEAT_ALERT` — 作弊嫌疑告警
- `CHEAT_REPORT` — 检测报告推送
- `ADMIN_COMMAND` — 管理员指令

#### GameRoom.java

在四个关键游戏节点嵌入反作弊数据采集：

1. **玩家加入**（`addPlayer`）：调用 `antiCheat.registerPlayer()`
2. **叫分**（`handleBid`）：调用 `antiCheat.recordBidAction()`，传入当前手牌用于强度评估
3. **出牌**（`handlePlay`）：调用 `antiCheat.recordPlayAction()`
4. **过牌**（`handlePass`）：调用 `antiCheat.recordPassAction()`
5. **游戏结束**（`endGame`）：调用 `antiCheat.recordGameOutcome()`，自动触发检测

新增 `handleAdminCommand()` 方法，提供服务器端管理命令入口。

#### ClientHandler.java

在 `handleMessage()` 的 switch 中新增 `ADMIN_COMMAND` 分支，支持通过客户端发送管理命令。

#### GameServer.java

新增管理控制台守护线程，从服务器终端标准输入读取命令并转发给 `GameRoom.handleAdminCommand()`。

## 管理员控制台命令

```
flagged                          # 查看所有被标记的可疑玩家
report <玩家ID>                   # 生成指定玩家的详细检测报告
whitelist add <玩家ID>            # 将玩家加入白名单
whitelist remove <玩家ID>         # 从白名单移除
whitelist list                    # 查看当前白名单
review <玩家ID> approve           # 人工复核：确认可疑
review <玩家ID> reject            # 人工复核：排除嫌疑
review <玩家ID> whitelist         # 人工复核：加入白名单
```

## 编译验证

`mvn compile` 编译成功，24个源文件全部通过，0 错误 0 警告。

## 文件清单

```
src/main/java/com/ddz/anticheat/
├── AntiCheatEngine.java        # 引擎主类（单例）
├── BehaviorRecord.java         # 行为记录数据模型
├── BiddingAnalyzer.java        # 叫分策略分析器
├── DetectionReport.java        # 检测报告
├── HandStrengthEvaluator.java  # 手牌强度评估器
├── RiskModel.java              # 风控评分模型
├── TimingAnalyzer.java         # 出牌时间间隔分析器
├── WinRateAnalyzer.java        # 胜率波动分析器
└── WhitelistManager.java       # 白名单管理器

src/main/java/com/ddz/common/
└── MessageType.java            # 新增 CHEAT_ALERT/CHEAT_REPORT/ADMIN_COMMAND

src/main/java/com/ddz/server/
├── ClientHandler.java          # 新增 ADMIN_COMMAND 处理
├── GameRoom.java               # 嵌入反作弊数据采集 + 管理命令入口
└── GameServer.java             # 新增管理控制台线程
```
