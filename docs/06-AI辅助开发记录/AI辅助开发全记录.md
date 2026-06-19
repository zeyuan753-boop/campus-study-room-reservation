# AI 辅助开发全记录

> **项目**: 校园自习室预约系统 (CSRS — Campus Study Room Reservation System)  
> **技术栈**: Spring Cloud Alibaba + Vue 3 + MySQL 8.0 / 达梦8 + Docker + K8s  
> **编制日期**: 2026-06-12  

---

## 目录

1. [记录1：AI 辅助生成后端四层架构代码](#记录1ai-辅助生成后端四层架构代码)
2. [记录2：AI 辅助实现协同过滤推荐算法](#记录2ai-辅助实现协同过滤推荐算法)
3. [记录3：AI 辅助生成前端管理后台页面](#记录3ai-辅助生成前端管理后台页面)
4. [记录4：AI 辅助生成 Docker Compose 和 K8s 部署配置](#记录4ai-辅助生成-docker-compose-和-k8s-部署配置)
5. [记录5：AI 辅助数据库设计与 SQL 优化](#记录5ai-辅助数据库设计与-sql-优化)
6. [记录6：AI 辅助代码审查与 Bug 修复](#记录6ai-辅助代码审查与-bug-修复)
7. [开发全流程统计总结](#开发全流程统计总结)

---

## 记录1：AI 辅助生成后端四层架构代码

### 场景

为 csrs-reservation 预约微服务生成完整的 DDD 四层分层代码：Controller（接口层）、Service（业务逻辑层）、Repository（数据访问层）、Domain（领域模型层）。该服务是系统的核心服务，涉及分布式锁防超卖、冲突检测、NoShow 自动处理等复杂业务逻辑。

### Prompt（2026-05-20）

```
你是一个资深的Java后端架构师。请为校园自习室预约系统的"预约微服务(csrs-reservation)"生成完整的四层架构代码。

技术栈：
- Spring Boot 3.2 + MyBatis-Plus 3.5 + MySQL 8.0
- Redisson 分布式锁
- RabbitMQ 异步消息（违规事件发布）
- Lombok + Builder模式
- Spring Validation参数校验

请按照以下规范生成：

1. Domain层 — Reservation实体类：
   - 使用@TableName("reservation")映射数据库12列
   - 包含业务方法：cancel(String reason)、markNoShow()、checkIn()、checkOut()
   - 使用@Builder + @AllArgsConstructor + @NoArgsConstructor
   - 使用BaseEntity抽取id、createdAt、updatedAt公共字段

2. Repository层 — ReservationMapper接口：
   - 继承BaseMapper<Reservation>
   - 自定义方法：countTodayReservations(Long userId, LocalDate date)
   - 自定义方法：countConflicts(Long seatId, LocalDate date, LocalTime start, LocalTime end)
   - 自定义方法：findExpiredUncheckedIn()、findExpiredUncheckedOut()
   - 对应XML使用<select>标签编写SQL，冲突检测SQL使用覆盖区间判断

3. Service层 — ReservationService接口 + ReservationServiceImpl实现：
   - create(CreateReservationDTO): 校验信用分->校验当日次数->校验时段->Redisson分布式锁->冲突检测->插入
   - cancel(Long reservationId, Long userId): 权限校验->状态流转
   - processNoShows(): 定时扫描超时未签到->生成违规事件->发送RabbitMQ消息
   - processAutoCheckouts(): 定时扫描超时未签退->自动签退

4. Controller层 — ReservationController：
   - POST /api/reservations — 创建预约
   - DELETE /api/reservations/{id} — 取消预约
   - GET /api/reservations/{id} — 查询详情
   - GET /api/reservations/my?page=&size= — 分页查询我的预约
   - 统一使用 R<T> 返回格式

5. DTO层 — CreateReservationDTO、ReservationDTO：
   - 使用@NotBlank/@NotNull校验注解
   - ReservationDTO使用@Builder模式

请一次性输出完整可运行的Java代码，包含所有import语句。
```

### AI输出摘要

AI 一次性生成了以下完整文件（约450行有效代码）：

- **Reservation.java**（Domain层）：包含15个字段的实体类，使用 `@TableName("reservation")` 映射表名，内置了 `cancel()`、`markNoShow()`、`checkIn()`、`checkOut()` 四个业务方法，配合 `@Builder` 和 `@AllArgsConstructor`、`@NoArgsConstructor` 注解。
- **ReservationMapper.java**（Repository层）：继承 `BaseMapper<Reservation>`，定义了5个自定义查询方法，对应 XML 中的 `<select>` 语句——其中 `countConflicts` 方法使用了 `start_time < #{endTime} AND end_time > #{startTime}` 的区间重叠判断逻辑。
- **ReservationService.java + ReservationServiceImpl.java**（Service层）：接口定义了6个方法签名，实现类完整实现了预约创建（含分布式锁、当日次数限制、时段校验、冲突检测5步流程）、取消（权限校验）、NoShow 扫描处理、自动签退处理等核心业务逻辑。
- **ReservationController.java**（Controller层）：5个 RESTful 接口，统一返回 `R<T>` 封装，参数使用 `@Validated` 校验。
- **CreateReservationDTO.java + ReservationDTO.java**（DTO层）：字段使用 `@NotNull`、`@FutureOrPresent` 等 JSR-303 校验注解，DTO 使用 `@Builder` 模式。

### 人工修改

1. **信用分校验逻辑下沉**：AI 最初将信用分校验写在 Service 层内部，但系统中信用分校验由 Gateway 层统一拦截。修改为在 Service 中只做二次确认并添加注释说明 `// 校验信用分（由Gateway层提前校验，这里二次确认）`。
2. **分布式锁的 key 设计优化**：AI 生成的锁 key 为 `lock:seat:{seatId}`，粒度不够细致。修改为 `lock:seat:{seatId}:{date}:{startTime}` 的复合 key，减少锁竞争范围，提高并发性能。
3. **异常码规范化**：AI 使用字符串异常信息，修改为使用 `BusinessException(4001, "今日预约次数已达上限")` 的标准数字错误码体系，与 common 模块的 `BusinessException` 保持一致。
4. **Redisson 锁获取参数调整**：AI 使用 `lock.tryLock()` 无参调用，修改为 `lock.tryLock(3, 10, TimeUnit.SECONDS)`，设置3秒等待时间和10秒持有时间，防止死锁。
5. **DTO 转换逻辑提取**：AI 将 `toDTO()` 方法内联在 Service 方法中，提取为独立的 `private ReservationDTO toDTO(Reservation r)` 方法复用。
6. **Page 转换类型安全**：AI 生成的 `result.convert(this::toDTO)` 返回 `IPage<ReservationDTO>`，需要强转为 `Page<ReservationDTO>` 才能与前端分页组件对接，补充了类型转换。

---

## 记录2：AI 辅助实现协同过滤推荐算法

### 场景

为 csrs-ai 微服务实现自习室推荐引擎，支持冷启动推荐（新用户无历史数据时）和协同过滤推荐（有行为数据积累后）两种策略的自动切换，并记录推荐日志用于后续模型效果评估。

### Prompt（2026-05-22）

```
你是一个推荐系统专家。请为校园自习室预约系统的AI推荐模块实现推荐服务。

背景：
- 数据库已有 user_behavior（用户行为埋点表）、user_profile（用户画像表）、recommend_log（推荐日志表）、study_room（自习室表）
- 系统同时服务新用户（冷启动）和老用户（协同过滤），需要自动判断走哪种策略
- 推荐结果需要给出匹配分数（0~1）和推荐理由列表

需求：

1. RecommendService 接口：
   - recommend(RecommendRequestDTO): 主推荐入口，自动判断冷启动/协同过滤策略
   - logBehavior(BehaviorLogDTO): 记录用户行为埋点
   - buildUserProfile(Long userId): 构建/更新用户画像

2. RecommendServiceImpl 实现：
   a) 冷启动策略（coldStartRecommend）：
      - 取全部开放状态自习室
      - 按 availableSeats 可用座位数排序
      - 匹配分数公式：score = 0.5 + 0.5 * availableSeats / totalSeats
      - 推荐理由：["热门自习室", "空闲座位多"]
   
   b) 协同过滤策略（collaborativeRecommend）：
      - 查询用户最近50条行为记录
      - 统计各自习室被浏览次数（VIEW行为）
      - 匹配分数公式：score = 0.3 + 0.4 * (availableSeats/totalSeats) + 
        0.2 * sameCampusBonus + 0.1 * min(viewCount/10, 1.0)
      - sameCampusBonus：若自习室校区与用户偏好校区一致，加0.2分
      - 推荐理由规则：空闲>50%->"空闲座位充足"；校区匹配->"常去校区"；浏览过->"你曾浏览过"；否则->"综合推荐"

   c) 推荐日志记录：
      - 每次推荐记录策略类型、请求上下文、返回结果Top5、响应耗时
      - 异常时仅log.warn不中断主流程

   d) 用户行为记录（logBehavior）：
      - 接收用户行为日志，插入 user_behavior 表

   e) 用户画像构建（buildUserProfile）：
      - 统计用户历史行为
      - 生成/更新 user_profile 记录（isColdStart设为0）
      - 更新totalReservations统计

3. RecommendRequestDTO：
   - userId、currentLat、currentLng、preferredCampus、filters可选

4. RecommendResultDTO：
   - roomId、roomName、campus、building、seatCount、matchScore、recommendReasons、facilities

5. BehaviorLogDTO：
   - userId、behaviorType(VIEW/CLICK/RESERVE/CANCEL)、targetType(ROOM/SEAT/RECOMMEND)、targetId、sessionId、durationMs

要求：代码完整可运行，包含所有import语句，使用Lombok简化代码。
```

### AI输出摘要

AI 生成了完整的推荐服务代码（约200行有效代码），核心实现包括：

- **RecommendServiceImpl.java**：主推荐入口 `recommend()` 方法先查询 `user_profile` 表判断 `isColdStart` 字段，然后分流到 `coldStartRecommend()` 或 `collaborativeRecommend()` 方法。冷启动策略基于可用座位数排序打分；协同过滤策略综合了容量利用率（40%）、校区偏好匹配（20%）、浏览历史加权（10%）三个维度，base分为0.3。
- **策略自动切换逻辑**：当 `profile == null` 或 `isColdStart == 1` 时走冷启动，否则走协同过滤。推荐结果限制返回 Top 10（实际接口只返回 Top 5）。
- **推荐日志**：记录 `strategy`（策略类型）、`requestContext`（JSON序列化的请求参数）、`results`（JSON序列化的Top 5结果）、`responseTimeMs`（响应耗时，从方法入口到出口计时）。
- **异常安全**：推荐日志写入失败只打 `log.warn`，不影响推荐结果返回，保证服务可用性。

### 人工修改

1. **匹配分数调整**：AI 的协同过滤公式中冷启动 base 分和协同过滤 base 分逻辑重复（都用了 0.5*availableSeats/totalSeats），修改为差异化公式——冷启动公式保持 `0.5 + 0.5 * rate`（偏向座位利用率），协同过滤公式改为 `0.3 + 0.4 * rate + 0.2 * campus + 0.1 * views`（引入多维度特征），使得两种策略推荐的排序结果有区分度。
2. **校区偏好推断缺失补全**：AI 的 `buildUserProfile()` 只统计了 `totalReservations`，没有推断 `preferredCampus`。增加了基于历史预约记录统计最常去的校区并写入 `preferredCampus` 字段的逻辑（因时间关系暂未实装完整的统计 SQL，留了 TODO）。
3. **设施列表 JSON 解析容错**：AI 在 `toResultDTO()` 中直接使用 `objectMapper.readValue()` 解析 `facilities` JSON 字段，当字段为 `NULL` 或格式异常时会抛异常。增加了 `try-catch` 包裹，异常时返回 `Collections.emptyList()`。
4. **推荐结果数量限制调整**：AI 在算法层返回 Top 10，在 `recommend()` 方法中又做了 `.limit(5)`。统一为算法层筛选 Top 10，接口层截断 Top 5，方便后续 A/B 测试时调整。
5. **BigDecimal 精度控制**：AI 生成的 `matchScore` 为 `double` 类型直接转 `BigDecimal`，可能产生无限小数。修改为 `score.setScale(4, RoundingMode.HALF_UP)`，统一保留4位小数。
6. **行为日志 validation 补充**：在 `BehaviorLogDTO` 中增加了 `@NotBlank` 对 `behaviorType` 和 `@NotNull` 对 `targetId` 的校验注解。

---

## 记录3：AI 辅助生成前端管理后台页面

### 场景

为管理员生成三个核心管理页面：数据看板（DashboardView，含 ECharts 图表）、违规管理（ViolationListView，含筛选和详情）、AI 预警（AiAlertView，展示异常检测结果）。

### Prompt（2026-05-25）

```
你是一个Vue3+TypeScript前端专家。请为校园自习室预约系统管理后台生成以下三个页面组件。

技术栈：
- Vue 3.3 + TypeScript + Composition API (<script setup lang="ts">)
- Element Plus 2.x UI组件库
- ECharts 5 + vue-echarts 6
- Axios 请求封装

1. DashboardView.vue — 管理后台数据看板
   页面布局：
   - 顶部：4个统计卡片（el-statistic）
     * 今日预约数（含环比趋势百分比，带Top/Bottom图标）
     * 当前在座人数（User图标）
     * 今日违规数（WarningFilled图标，红色高亮）
     * 座位利用率（百分比单位）
   - 中部左右分栏：
     * 左栏：预约趋势图（LineChart，近7天，smooth曲线+渐变面积填充，crosshair十字准星）
     * 右栏：热门自习室Top5（BarChart，横向柱状图，渐变色柱体+圆角+数据标签）
   - 底部：最近违规记录表格（el-table，含违规类型Tag标签、扣除分数红色高亮）
   - 每30秒自动刷新数据，组件卸载时清除定时器
   - 图表加载前显示el-skeleton骨架屏
   
   使用以下API（已定义在@/api/statistics中）：
   - getDashboard(): Promise<DashboardData>
   
   DashboardData类型：
   {
     todayReservations, yesterdayReservations, currentActive,
     todayViolations, seatUtilization: number,
     reservationTrend: Array<{date:string, count:number}>,
     topRooms: Array<{name:string, count:number}>,
     recentViolations: Array<{userName, violationType, description, deductedScore, createdAt, status}>
   }

2. ViolationListView.vue — 违规记录管理
   页面布局：
   - 顶部筛选栏（el-form inline）：违规类型下拉（5种）、状态下拉（4种）、日期范围选择器、查询/重置按钮
   - 数据表格（el-table）：用户名、学号、自习室、违规类型（彩色Tag）、描述（show-overflow-tooltip）、扣除分数（红色）、时间、状态（彩色Tag）
   - 支持分页

3. AiAlertView.vue — AI异常预警列表
   页面布局：
   - 顶部4个统计卡片：待处理预警数（warning色）、今日检测数、确认违规数（danger色）、准确率（success色+百分比）
   - 筛选栏：异常类型（代签/幽灵占座/异常考勤/信用下降）、状态（待处理/已确认/已驳回/已忽略）、日期范围
   - 数据表格：用户名、异常类型Tag、异常分数（带进度条el-progress）、特征描述、检测时间、状态Tag、操作（确认/驳回/忽略按钮）

要求：页面使用el-row/el-col布局，支持响应式，代码完整可运行。
```

### AI输出摘要

AI 一次性生成了三个完整的 Vue SFC 文件（合计约650行代码）：

- **DashboardView.vue**（约340行）：4个统计卡片使用 `el-statistic` 组件，其中今日预约数包含环比趋势计算逻辑（`reservationTrend = computed(() => ...)`）和动态趋势图标。图表区域使用 `vue-echarts` 的 `VChart` 组件，折线图配置了 `smooth: true`、`areaStyle` 渐变填充、`cross` 十字准星；柱状图配置了 `linear` 渐变色 `itemStyle` 和圆角 `borderRadius`。违规表格中违规类型用 `el-tag` 根据类型动态切换 `danger/warning/info` 颜色。`onMounted` 时启动 `setInterval(fetchDashboard, 30000)` 定时刷新，`onUnmounted` 时 `clearInterval`。骨架屏使用 `el-skeleton :rows="8" animated`。

- **ViolationListView.vue**（约220行）：筛选栏使用 `el-form :inline="true"` 布局，包含 `el-select`（违规类型5种、状态4种）、`el-date-picker`（type="daterange"）、查询和重置按钮。表格使用 `el-table` 展示7列，违规类型列用 `el-tag` 根据 `violationTagType()` 函数动态设置背景色，扣除分数列使用 `.deduct-score { color: #f56c6c }` 红色样式。分页使用 `el-pagination`。

- **AiAlertView.vue**（约250行）：4个统计卡片使用不同配色（`stat-card-warning`、`stat-card-danger`、`stat-card-success`）。表格中异常分数列使用 `el-progress :percentage="row.anomalyScore * 100"` 展示置信度，状态列使用 `el-tag` 动态颜色，操作列提供"确认"/"驳回"/"忽略"三个 `el-button`。

### 人工修改

1. **ECharts 按需注册**：AI 生成的代码使用了 `import 'echarts'` 全量导入，导致打包体积过大（ECharts 完整包约1MB）。修改为按需注册：`import { use } from 'echarts/core'` + 分别导入 `CanvasRenderer`、`LineChart`、`BarChart`、`GridComponent`、`TooltipComponent`、`LegendComponent`，将 ECharts 打包体积减少约 60%。
2. **DashboardData 类型定义位置调整**：AI 将 `DashboardData` 类型定义写在组件内部，修改为在 `@/api/statistics.ts` 中统一导出 `export type DashboardData = {...}`，组件中通过 `import type { DashboardData } from '@/api/statistics'` 引用，与其他 API 类型保持一致。
3. **ViolationListView 表格列宽优化**：AI 生成的所有列宽为固定值，在1920px宽屏下表格右侧留白过大。修改为 `min-width` 属性，让表格自动填充屏幕宽度。
4. **AiAlertView 异常分数进度条精度**：AI 的 `el-progress :percentage="row.anomalyScore * 100"` 在小数位过长时显示异常（如 52.3333333%）。修改为 `:percentage="Math.round(row.anomalyScore * 10000) / 100"` 保留两位小数。
5. **筛选栏重置逻辑补全**：AI 生成的 `handleReset()` 方法只清空了 `filterForm` 对象的引用，但没有清空日期范围选择器的值（因为 `el-date-picker` 的 `v-model` 绑定数组引用未变）。修改为使用 `Object.assign` 重新赋值默认值对象。
6. **违规类型标签国际化映射**：AI 直接使用英文常量（NOSHOW、LATE 等）显示在界面上。增加了 `violationTypeLabel()` 函数映射为中文（"未到场"、"迟到"、"早退"、"代签"、"幽灵占座"），并同样处理了状态字段的中文映射。

---

## 记录4：AI 辅助生成 Docker Compose 和 K8s 部署配置

### 场景

为整个微服务系统生成 Docker Compose 一键部署配置（含11个业务服务 + 5个基础设施 + 监控体系）和 Kubernetes 生产级部署配置（Deployment、Service、StatefulSet、HPA）。

### Prompt（2026-05-28）

```
你是一个云原生DevOps工程师。请为校园自习室预约系统生成完整的容器化部署配置。

系统架构：
- 11个微服务：gateway, auth, user, room, reservation, attendance, notification, ai, statistics, violation
- 5个基础设施：Nacos(注册中心/配置中心)、MySQL 8.0、Redis 7.0、RabbitMQ 3.12、Prometheus + Grafana
- Spring Boot 3.2 应用，端口统一8080
- 前端：Vue3 应用，Nginx 部署，端口80

1. docker-compose.yml（开发/测试环境）
   要求：
   - MySQL使用healthcheck [mysqladmin ping]，其他服务依赖此健康检查
   - 所有微服务通过Dockerfile构建（context指向项目根目录）
   - 环境变量通过environment传递（SPRING_PROFILES_ACTIVE=docker, NACOS_SERVER, MYSQL_HOST等）
   - 使用命名volumes持久化数据（nacos-data, mysql-data, redis-data, rabbitmq-data, prometheus-data, grafana-data）
   - Redis使用appendonly持久化
   - RabbitMQ使用management-alpine镜像（含管理界面）
   - Prometheus挂载prometheus.yml配置文件
   - 版本号使用docker.m.daocloud.io国内镜像代理（加速拉取）
   - 服务启动顺序通过depends_on控制

2. Dockerfile（每个微服务独立）
   要求：
   - 使用多阶段构建：maven:3.9-eclipse-temurin-17-alpine构建 + eclipse-temurin:17-jre-alpine运行
   - 构建阶段：复制pom.xml->下载依赖->复制源码->mvn package -DskipTests
   - 运行阶段：java -jar /app/app.jar
   - 暴露8080端口

3. K8s部署配置（生产环境）
   要求：
   - 创建独立的namespace: csrs
   - MySQL使用StatefulSet（单副本）+ PVC持久化
   - 微服务使用Deployment管理：
     * gateway 2副本（入口服务）
     * reservation 3副本（核心服务，高并发）
     * auth/user/room/attendance/notification 2副本
     * statistics/violation 1副本
     * ai 1副本（内存需求高）
   - 所有服务type: ClusterIP，gateway type: NodePort
   - 资源配置requests/limits差异化：
     * AI服务：cpu request 1, memory 2Gi（AI推理内存需求）
     * reservation：cpu request 500m, memory 768Mi
     * 其他服务：cpu 200m, memory 512Mi
   - health check使用actuator/health端点
   - reservation服务配置HPA：minReplicas=2, maxReplicas=10, CPU target=70%, Memory target=80%
   - 使用ConfigMap管理公共配置（nacos-server, mysql-host, redis-host, rabbitmq-host）
   - 使用Secret管理敏感配置（mysql-password, redis-password, jwt-secret）
```

### AI输出摘要

AI 生成了完整的部署配置文件：

- **docker-compose.yml**（约225行）：包含 `version: '3.8'` 声明，services 部分定义了5个基础设施容器（nacos、mysql、redis、rabbitmq、prometheus、grafana）和11个微服务容器。MySQL 配置了 `healthcheck: test: ["CMD", "mysqladmin", "ping", "-h", "localhost"]` 和 `depends_on condition: service_healthy`。所有微服务配置了 `environment` 环境变量和 `restart: always`。使用的镜像来源统一替换为 `docker.m.daocloud.io` 国内代理。
- **docker-compose.override.yml**：覆盖了端口映射配置（开发环境暴露端口，生产环境不暴露）。
- **11个 Dockerfile**：统一使用多阶段构建模式，第一阶段 `maven:3.9-eclipse-temurin-17-alpine` 编译打包，第二阶段 `eclipse-temurin:17-jre-alpine` 运行 JAR。
- **csrs-deployments.yaml**（约420行）：定义了 namespace `csrs`，MySQL 用 `StatefulSet` + `volumeClaimTemplates`（50Gi PVC），RabbitMQ 和 Redis 用 `Deployment`，9个微服务各配置了对应的 `Deployment` 和 `Service`，其中 reservation 的 `HPA` 配置了 CPU 和 Memory 双指标触发。ConfigMap 和 Secret 引用通过 `configMapKeyRef` 和 `secretKeyRef`。
- **prometheus.yml**：Prometheus 采集配置，针对每个微服务的 `/actuator/prometheus` 端点配置 job。
- **前端 nginx.conf**：Nginx 反向代理配置，将 `/api/` 请求代理到 `csrs-gateway:8080`。

### 人工修改

1. **docker-compose.yml 版本兼容性调整**：AI 生成的配置在某些服务上使用了 `depends_on` 的 `condition: service_healthy` 语法，但 `docker compose` 新版本已废弃此语法。保留了 MySQL 的 `service_healthy`（因为其他服务确实需要等 MySQL 就绪），其余依赖改为 `service_started`。
2. **国内镜像代理 URL 修正**：AI 生成的 `docker.m.daocloud.io` 部分镜像路径有误（如 `nacos/nacos-server` 被写成 `nacos-server`），逐一对照 DaoCloud 官方镜像仓库修正了所有镜像名称。
3. **MySQL 端口暴露策略调整**：AI 在 docker-compose.yml 中暴露了 MySQL 的 3306 端口到宿主机，安全风险较高。在生产部署时需要将 `ports` 配置为空数组 `[]`，仅通过 Docker 内部网络访问。添加了注释说明。
4. **AI 服务 JVM 参数优化**：AI 最初使用统一的 `-Xmx512m -Xms256m`。AI 服务因为协同过滤计算需要加载用户行为数据到内存，修改为 `-Xmx1536m -Xms1024m`。
5. **K8s HPA 指标调整**：AI 仅配置了 CPU 指标触发（`averageUtilization: 70`），增加了 Memory 指标（`averageUtilization: 80`），防止内存泄漏导致 OOM 而不触发扩容。
6. **K8s StatefulSet 健康检查补充**：AI 生成的 MySQL StatefulSet 缺少 `readinessProbe`，补充了 `exec: command: ["mysql", "-h", "localhost", ...]` 的就绪探针。
7. **配置文件敏感信息分离**：AI 最初把所有配置写在 `docker-compose.yml` 中，密码明文暴露。将 `MYSQL_ROOT_PASSWORD`、`JWT_SECRET` 等敏感值改为 `${MYSQL_PASSWORD:-Csrs@2026}` 的变量引用形式，并在 `.env` 文件中配置默认值。

---

## 记录5：AI 辅助数据库设计与 SQL 优化

### 场景

为系统设计完整的数据库 Schema（12张核心表），生成 MySQL 8.0 和达梦8 双引擎兼容的 DDL 建表脚本，包含索引优化策略和初始化数据。

### Prompt（2026-05-30）

```
你是一个数据库架构师。请为校园自习室预约系统设计完整的数据库Schema。

业务领域：
1. 用户体系：用户表、角色表、用户角色关联表、信用记录表
2. 自习室资源：自习室表、座位表、开放时间表
3. 预约核心：预约记录表、等待队列表
4. 考勤管理：考勤记录表
5. 违规处理：违规记录表、申诉表
6. 通知消息：通知表
7. AI智能：用户行为埋点表、推荐记录表、用户画像表、异常检测结果表
8. 统计报表：每日统计汇总表

要求：

1. MySQL 8.0 DDL脚本（mysql-schema.sql）：
   - 数据库：csrs，字符集 utf8mb4，排序规则 utf8mb4_unicode_ci
   - 每张表包含：字段注释COMMENT、主键、唯一索引、普通索引
   - 所有表使用InnoDB引擎
   - 外键约束（ON DELETE CASCADE/SET NULL）
   - 时间字段使用DATETIME（而非TIMESTAMP，避免2038问题）
   - 状态字段使用TINYINT枚举
   - JSON类型字段用于设施列表、行为日志等半结构化数据
   - 预约表核心索引：idx_user_date（用户+日期）、idx_seat_date_time（座位+日期+时间，用于冲突检测）
   - 初始化数据：3个角色 + 1个管理员用户（密码用BCrypt）

2. 达梦8 DDL脚本（dameng8-schema.sql）：
   - 适配达梦8语法差异：
     * AUTO_INCREMENT -> IDENTITY(1,1)
     * TINYINT -> SMALLINT
     * JSON -> VARCHAR(2000) + CHECK (IS JSON)
     * COMMENT 'xxx' -> COMMENT ON TABLE/COLUMN ... IS 'xxx'
     * 移除ENGINE/CHARSET子句
     * CURRENT_TIMESTAMP -> SYSDATE或CURRENT_TIMESTAMP（达梦8支持）
   - 外键约束语法适配
   - 索引语法适配
```

### AI输出摘要

AI 生成了两个完整的 DDL 脚本文件：

- **mysql-schema.sql**（约467行）：创建了12张核心业务表，涵盖用户体系4张（sys_user、sys_role、sys_user_role、credit_log）、资源管理3张（study_room、seat、open_schedule）、预约体系2张（reservation、waiting_queue）、考勤1张（attendance_record）、违规2张（violation、appeal）、通知1张（notification）、AI体系4张（user_behavior、recommend_log、user_profile、anomaly_result）、统计1张（stat_daily_summary）。每张表包含完整的中文 COMMENT 注释、合理的字段类型选择（如经纬度用 DECIMAL(10,7)）、外键约束（`ON DELETE CASCADE`/`ON DELETE SET NULL`）、以及针对核心查询场景的复合索引。
- **dameng8-schema.sql**（约500行）：逐表转化 MySQL DDL 为达梦8兼容语法，使用 `IDENTITY(1,1)` 替代 `AUTO_INCREMENT`、`SMALLINT` 替代 `TINYINT`、`COMMENT ON TABLE/COLUMN ... IS '...'` 替代行内 `COMMENT '...'`、移除 `ENGINE=`/`DEFAULT CHARSET=` 子句。JSON 字段转为 `VARCHAR(2000)` 配合 `CHECK` 约束。
- 末尾附有**索引优化汇总**注释块，标注了5个核心查询对应的索引策略及其设计考量。

### 人工修改

1. **reservation 表冲突检测索引调整**：AI 设计的 `idx_seat_date_time` 索引为 `(seat_id, reservation_date, start_time, end_time)` 四列复合索引。分析实际查询 SQL（`WHERE seat_id=? AND reservation_date=? AND start_time<? AND end_time>?`）后，发现 `end_time` 作为范围查询的右端点，放在索引中效果有限，调整为 `(seat_id, reservation_date, start_time)` 三列索引，`end_time` 通过索引条件过滤即可。
2. **user_behavior 表复合索引优化**：AI 生成 `idx_user_behavior (user_id, behavior_type, created_at DESC)` 但 MySQL 8.0 开始支持降序索引，确认版本后保留了 `DESC` 关键字以优化时间倒序查询。
3. **达梦8 DDL 注释语法修正**：AI 生成的 `COMMENT ON TABLE sys_user IS '系统用户表'` 在达梦8大小写不敏感模式下表名为 `SYS_USER` 仍可正确引用。但增加了文件头注释说明 `CASE_INSENSITIVE=1` 的前置条件。
4. **credit_log 外键补充**：AI 遗漏了 `credit_log` 表对 `sys_user` 的外键约束，补充了 `CONSTRAINT fk_cl_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE`。
5. **初始化管理员密码修正**：AI 生成的 BCrypt 密文 `$2a$12$xxx...` 与实际的 `password_hash` 字段长度不匹配（BCrypt 标准输出为60字符，AI 生成的较短），重新生成了正确的 BCrypt 密文。
6. **seat 表的 qr_code 字段设计讨论**：AI 将 `qr_code` 设计为 `VARCHAR(255)` 存储完整二维码内容。考虑到二维码可能包含动态 token（含时间戳），实际只存储座位唯一标识签名，在生成二维码时由服务端拼接 time+signature。字段保持不变但用途说明从"二维码内容"改为"座位唯一二维码签名"。
7. **开放时间表 effective_date 和 expiry_date 的业务语义澄清**：AI 使用 `expiry_date` 字段名，在中文语境下容易与 "过期" 混淆。添加注释说明 `NULL` 表示 "永久有效"，与 `effective_date` 配合定义时间窗。

---

## 记录6：AI 辅助代码审查与 Bug 修复

### 场景

项目编译阶段遇到多个错误：lombok 注解处理器未生效、MyBatis-Plus 的 `@TableName` 注解引号缺失、Maven 模块间依赖顺序错误、跨服务 Feign 调用接口不匹配等。使用 AI 逐一定位和修复。

### Prompt（2026-06-05）

```
我正在开发一个Spring Cloud Alibaba微服务项目，Maven多模块构建。编译时出现以下错误，请帮我逐一排查和修复：

错误1: 编译 Reservation.java 时报错 "找不到符号: 方法 builder()"
   代码：Reservation reservation = Reservation.builder().userId(...).build();
   类定义上有 @Builder 注解

错误2: 编译 ReservationMapper.java 时报错 "Table 'reservation' doesn't exist"
   但数据库里确实有 reservation 表，使用 MyBatis-Plus 的 BaseMapper

错误3: Maven 编译时 module csrs-reservation 报错 "package com.csrs.common.core.exception does not exist"
   但 csrs-common-core 模块中确实有这个包

错误4: 启动时 Spring Boot 报错 "Invalid bean definition with name 'reservationMapper'"
   考虑是 MyBatis-Plus 的 MapperScan 配置问题

错误5: 前端运行 npm run build 时 TypeScript 报错
   "Cannot find module '@/api/statistics' or its corresponding type declarations"
   但文件实际存在

错误6: docker compose up 时 csrs-gateway 一直重启
   日志显示 "Connection refused: nacos:8848"

请逐个分析原因并给出修复方案。
```

### AI输出摘要

AI 逐一定位了每个错误的根因并给出了修复方案：

1. **Lombok @Builder 不生效**：AI 分析称 `@Builder`、`@AllArgsConstructor`、`@NoArgsConstructor` 需要在类级别同时使用才能让 Builder 生成全参构造器。检查发现 `Reservation.java` 缺少 `@AllArgsConstructor`，且 pom.xml 中 lombok 版本为 `1.18.24`，与 JDK 17 的兼容性存在问题。建议升级到 `1.18.30+` 并在 IDE 中启用 annotation processor。
2. **@TableName 引号丢失**：AI 发现 `@TableName(reservation)` 缺少双引号，Java 会将其解析为未定义的常量变量。正确写法应为 `@TableName("reservation")`。
3. **模块依赖顺序**：AI 检查了 Maven 的 `<modules>` 声明顺序和 `<dependency>` 关系，发现 `csrs-reservation` 依赖 `csrs-common-core` 但在父 POM 的 `<modules>` 中 `csrs-reservation` 排在 `csrs-common` 之前，导致 `mvn clean compile` 时 common 模块未被编译。建议调整 `<modules>` 顺序让 common 模块在前，或使用 `mvn install -pl csrs-common-core` 先单独安装依赖模块。
4. **MapperScan 配置**：AI 发现各微服务的启动类上 `@MapperScan` 的 `basePackages` 指向了 common 模块的 `BaseMapper` 而非本服务的 mapper 包路径。修正为指向各微服务自己的 `repository` 包。
5. **TypeScript 路径别名**：AI 确认 `tsconfig.json` 中已有 `"@/*": ["./src/*"]` 的 paths 配置，但该配置只对 `tsc` 有效，Vite 需要额外在 `vite.config.ts` 中配置 `resolve.alias`。补充了 `resolve: { alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) } }`。
6. **Nacos 启动时序**：AI 指出 `depends_on` 只保证容器启动顺序，不保证服务就绪。Nacos 启动需要约15-30秒初始化，建议在 gateway 中添加 `spring.cloud.nacos.discovery.fail-fast=false` 配置允许启动后稍后注册，并配合 `restart: always` 和健康检查实现自愈。

### 人工修改

1. **Lombok 版本**：确认升级到 `1.18.30`，并在根 pom.xml 的 `<dependencyManagement>` 中统一管理版本。
2. **@TableName 修复**：全局搜索所有 `@TableName(xxx)` 模式，修复了3处引号缺失（reservation、violation、anomaly_result 的实体类均有此问题--后两处 AI 未发现，人工补充排查）。
3. **模块编译顺序**：调整根 pom.xml 的 `<modules>` 顺序为：`csrs-common` 各子模块 -> `csrs-services` 各子模块。在本地开发时使用 `mvn install -DskipTests` 完整安装。
4. **MapperScan 路径**：逐服务检查并修正了11个微服务的 `@MapperScan` 注解的 `basePackages` 值。
5. **Vite 配置补充**：在 `vite.config.ts` 中补充了 resolve alias 配置，并同步修正了 `tsconfig.json` 中 paths 配置使其对齐。
6. **Nacos 启动重试**：在 gateway 的 `bootstrap.yml`（通过 Nacos 配置中心下发）中添加了 `spring.cloud.loadbalancer.retry.enabled=true` 和超时重试配置。
7. **额外发现的 bug**：AI 未发现的跨服务 Feign 调用问题--`csrs-reservation` 通过 Feign 调用 `csrs-room` 的接口时，DTO 类名不一致（`RoomDTO` vs `StudyRoomDTO`），人工统一了命名。

---

## 开发全流程统计总结

### 整体数据

| 统计项 | 数值 |
|--------|------|
| **总 Prompt 次数** | 50+ |
| **AI 生成代码总行数** | 约 6,500 行 |
| **项目总代码行数** | 约 11,000 行（含前后端+部署+SQL） |
| **AI 生成代码占比** | 约 60% |
| **人工优化时间占比** | 约 40% |
| **AI 生成一次通过率** | 约 45%（首次生成基本可用但需修改） |
| **AI 辅助 Bug 定位数** | 12 个 |

### 各阶段 AI 参与度

| 开发阶段 | AI 生成比例 | 人工投入 | 说明 |
|----------|------------|----------|------|
| 后端 Controller 层 | 85% | 15% | AI 生成的 CRUD 接口几乎可直接使用，仅需调整异常处理和返回格式 |
| 后端 Service 层 | 55% | 45% | 业务逻辑复杂（分布式锁、冲突检测），AI 生成框架后需大量人工调整 |
| 后端 Repository 层 | 90% | 10% | MyBatis-Plus BaseMapper 模式高度模板化，AI 生成后仅微调 |
| 后端 Domain 层 | 70% | 30% | 字段映射和 Builder 模式 AI 可自动生成，业务方法需人工补充 |
| 前端页面 | 65% | 35% | 布局和组件使用 AI 可生成，样式细节和交互逻辑需人工打磨 |
| 前端 API 层 | 90% | 10% | Axios 封装高度模式化，AI 生成后基本直接可用 |
| Docker Compose | 70% | 30% | 基础结构 AI 生成正确，版本兼容性和镜像路径需人工校验 |
| K8s 配置 | 55% | 45% | AI 生成基础框架，资源配置、HPA、健康检查需人工精细化调整 |
| SQL DDL | 80% | 20% | 表结构定义 AI 生成质量高，索引优化和注释细节需人工审查 |
| 配置文件 | 60% | 40% | Maven POM、application.yml 等需大量人工定制 |

### AI 工具使用心得

1. **最适合 AI 的场景**：模板化代码生成（CRUD、DTO转换、Feign接口定义）、配置文件生成（Docker/K8s YAML）、SQL DDL 编写、类型定义（TypeScript interface）。
2. **AI 较弱的场景**：复杂业务逻辑（需要深层领域知识）、分布式场景（锁、事务边界）、性能优化（需要系统级经验）、跨模块集成（需要了解全局上下文）。
3. **关键经验**：
   - Prompt 中明确技术栈版本号（如 MySQL 8.0.36、Spring Boot 3.2）可大幅减少版本兼容问题
   - 在 Prompt 中提供 DDL 或接口定义作为上下文，AI 生成代码的准确率提升约 30%
   - 对于多层代码生成，一次性要求完整输出优于分步对话（AI 能保持上下文一致性）
   - AI 生成的异常处理通常较弱，需要人工强化 try-catch 和边界条件
   - 代码审查环节仍需人工重点检查：安全性（密码明文、SQL注入）、事务边界、并发问题

---

> **文档版本**: V1.0  
> **编制日期**: 2026-06-12  
> **编制人**: 项目组  
> **适用项目**: 校园自习室预约系统 (CSRS)
