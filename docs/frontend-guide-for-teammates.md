# UM-Rate 前端说明书（队友版）

> 依据：`web/index.html`（与 `um-rate-prototype.html` 完全一样）。整个网站只有这一个文件，没有另外的 JS 或 CSS。
> 现在的状态：前端用的是**假数据**（都放在 JS 的 `state` 对象里），还没有接 Java。下面每一项的"后端要做什么"，就是接上 Java 之后要替换掉的地方。
> 标记说明：**【Java】** 表示 Java Backend 要接住；**【AI】** 表示要靠 AI Engineer（`AIService`）；**【纯前端】** 表示只是画面变化，不用接后端。

---

## 一、整站功能地图

网址用 `#` 切换页面（hash router），一共 13 种画面：

| 网址 | 页面 | 谁能进 | 一句话说明 |
|---|---|---|---|
| `#home` | 首页 | 所有人 | 访客看到扇形卡片封面；登录后换成"Welcome back"欢迎区 |
| `#cat-course` | Courses 课程 | 所有人 | 有学院、科系、年级、搜索框和筛选器 |
| `#cat-cafe` | Food 食物 | 所有人 | 筛选器：高分、RM10 以下、有冷气、开到很晚 |
| `#cat-spot` | Study spots 自习室 | 所有人 | 筛选器：很安静、插座多、容易有位、开到很晚 |
| `#cat-party` | Parties 政党 | **只限登录学生** | 访客看到的是锁定页 |
| `#item-<ID>` | 详情页（如 `#item-C001`） | 所有人；政党详情只限登录 | 分数、分布、AI 总结、评价列表 |
| `#search` | 搜索 | 所有人 | 访客搜不到政党结果，会提示有几条被隐藏 |
| `#pick` | 选择要评价什么 | **要登录** | 所有项目的列表，点一个就进入写评价 |
| `#write-<ID>` | 写评价 / 编辑评价 | **要登录** | 打星、写留言、上传照片 |
| `#me` | Your reviews 我的评价 | **要登录** | 编辑、删除自己的评价，查看自己的建议 |
| `#suggest` | 建议新增项目 | **要登录** | 搜不到的课程或地点，请 moderator 加进来 |
| `#admin` | Moderation desk 审核台 | **只限 moderator** | 审核被标记或被检举的评价、处理建议、新增项目 |
| `#login` | 登录 | 所有人 | 左边是翻转卡，右边是登录表单 |
| `#credits` | 照片来源 | 所有人 | 列出每张示范照片的作者和授权 |
| 其他网址 | 找不到 | — | 显示 `ItemNotFoundException` |

**自动跳转规则**：没登录的人打开 `#me`、`#admin`、`#pick`、`#suggest`、`#write-…` 时，会被送到 `#login`，弹出 `NotLoggedInException` 提示。登录成功后，会自动回到原本要去的页面。

**两种身份**：
- **学生**：Tan Mei Ling，学号 22102345，密码 demo1234（登录表单已经预先填好）
- **Moderator**：按"Sign in as moderator (demo)"就直接登入，学号 00000001

---

## 二、每一个按钮和交互

### 1. 顶栏（每一页都有）

| 控件 | 位置 | 点下去会怎样 | 后端要做什么 |
|---|---|---|---|
| **UM-Rate** logo | 左上 | 回首页 | 【纯前端】 |
| **Home / Courses / Food / Study spots / Parties / Search** | 中间的导航条 | 切换页面；金色底块会像橡皮筋一样滑过去。没登录时 Parties 旁边有一个锁 | 【纯前端】 |
| **Sign in** | 右上（没登录时） | 去 `#login` | 【纯前端】 |
| **Rate something** | 右上（一直都在） | 去 `#pick`；没登录会先被送去登录 | 【纯前端】 |
| **Moderation** | 右上（moderator 才有） | 去 `#admin` | 【纯前端】 |
| **头像按钮**（名字缩写） | 右上（登录后） | 打开小菜单：名字、学号、Your reviews、Moderation desk（moderator 才有）、Log out。点菜单外面或按 Esc 会关掉 | 【纯前端】 |
| **Log out** | 头像菜单里 | 退出登录，回首页，提示"Logged out" | 【Java】`POST /api/logout`，删除 session |
| 页脚 **Photo credits** | 页面最下面 | 去 `#credits` | 【纯前端】 |

### 2. 首页 `#home`

**访客看到的封面（扇形卡片）**

| 控件 | 点下去会怎样 | 后端要做什么 |
|---|---|---|
| 扇形卡片（最多 12 张，这学期最多人按 Helpful 的评价，每个分类至少一张；访客看不到政党） | 每 3.5 秒自动换下一张。鼠标停在上面、拖动中、或刚碰过的 4 秒内都会暂停 | 【Java】需要"本学期评价，按 helpful 由高到低排序"的资料 |
| 点**旁边**的卡片 | 那张卡转到中间，不会跳页 | 【纯前端】 |
| 点**中间**的卡片 | 打开那一项的详情页 | 【纯前端】 |
| 鼠标或手指**拖动** | 整副卡跟着移动，放开后停在最近的一张 | 【纯前端】 |
| 触控板**左右两指滑动** | 切换卡片 | 【纯前端】 |
| 键盘 **← →** | 卡片有焦点时可以切换 | 【纯前端】 |

**登录后看到的欢迎区（取代封面）**

| 控件 | 点下去会怎样 | 后端要做什么 |
|---|---|---|
| 欢迎词 | 学生看到"你评了 N 项 · N 人觉得有帮助"；moderator 看到"N 则评价、N 个建议在等审核" | 【Java】我的评价数量和 helpful 总数；moderator 要 flagged 数和等待中的建议数 |
| **Rate something** | 去 `#pick` | 【纯前端】 |
| **Your reviews (N)**（学生） / **Moderation · N to check**（moderator） | 去 `#me` / `#admin` | 【纯前端】 |
| **Browse courses** | 去 `#cat-course` | 【纯前端】 |
| **Rate these next** 的 4 张小卡（学生才有） | 直接进入那一项的写评价页 | 【Java】"我还没评过、而且评价最多的项目"，每个分类优先选一个 |

**下面几个区块（所有人都有）**

| 控件 | 点下去会怎样 | 后端要做什么 |
|---|---|---|
| 统计数字（N ratings on N courses and places） | 滚到时数字会往上跳 | 【Java】总评分数、项目数 |
| **四张分类大卡**（Courses / Food / Study spots / Parties） | 进入该分类页。卡上会显示第 1 名和前 3 名；没登录时政党卡显示"Sign in to see" | 【Java】各分类按分数排序的列表 |
| **Fresh from campus** 的 All / 分类小药丸 | 切换到对应的分类页 | 【纯前端】 |
| 最新评价瀑布流 | 一次显示 8 则，快滚到底时自动再加载 8 则；全部看完会显示"You've seen all N reviews" | 【Java】`GET /api/reviews/latest?page=&size=8` |
| 瀑布流里的评价卡 | 去那一项的详情页 | 【纯前端】 |
| 第 4 张的 **Rate something** 提示卡 | 去 `#pick` | 【纯前端】 |

### 3. 分类页 `#cat-course` / `#cat-cafe` / `#cat-spot` / `#cat-party`

| 控件 | 只在哪一类有 | 点下去会怎样 | 后端要做什么 |
|---|---|---|---|
| **学院药丸**（All faculties + 有课程的学院，后面附数量） | Courses | 只显示该学院的课程，同时清掉科系选择 | 【Java】课程要带 faculty |
| **+N more faculties / Show fewer**（显示或收起没有课程的学院） | Courses | 展开或收起 | 【纯前端】 |
| **科系药丸**（选了学院才会出现） | Courses | 只显示该科系 | 【Java】课程要带 department；`ALL` 表示全院必修 |
| **年级药丸**（All years / Year 1–4） | Courses | 依课程代码的第一个数字筛选（WIX**1**002 = Year 1） | 【纯前端】 |
| **课程搜索框** | Courses | 边打字边筛选课程名称 | 【纯前端】（资料已经在页面上） |
| **筛选药丸**（每一类不一样，见下方） | 全部 | 点一下开启，再点一下关闭 | 【纯前端】 |
| 项目方块（tile） | 全部 | 去详情页 | 【纯前端】 |
| **Suggest "xxx"**（课程搜不到时） | Courses | 去 `#suggest`，名称已经帮你填好 | 见建议流程 |
| **Clear filters** | 全部 | 清掉筛选器、科系、年级和搜索字 | 【纯前端】 |
| **Suggest a course/cafe/…**（该分类完全没有项目时） | 全部 | 去 `#suggest`，分类已经帮你选好 | 见建议流程 |
| Latest in … 瀑布流 | 全部 | 同首页，一次 8 则 | 【Java】分类的最新评价，分页 |

各分类的筛选器：
- **Courses**：4 stars and up、Lighter workload（workload ≤ 3.5）、Easier（difficulty ≤ 3）
- **Food**：Highly rated（≥ 3.8）、Under RM10、Air-con、Open late
- **Study spots**：Very quiet、Plenty of sockets、Easy to get a seat、Open late
- **Parties**：Improving（这学期分数比第一学期高）、Keeps promises

**政党的锁定页**（访客打开 `#cat-party` 或政党详情时看到）：

| 控件 | 点下去会怎样 | 后端要做什么 |
|---|---|---|
| **Sign in with your matric number** | 去登录，登录后自动回到原本的政党页 | 【Java】政党相关的 GET 要先 `requireUser()`，没登录就回 401 `NotLoggedInException` |
| **Back home** | 回首页 | 【纯前端】 |

### 4. 详情页 `#item-<ID>`

| 控件 | 点下去会怎样 | 后端要做什么 |
|---|---|---|
| 返回药丸（← Courses / 学院 / 科系，其他分类是 ← Food 之类） | 回到分类页，并且自动套用该学院或科系的筛选 | 【纯前端】 |
| 大分数、星星、5★–1★ 分布条 | 只是显示 | 【Java】`GET /api/items/{id}`：criteriaAvg、avgScore、distribution、reviewCount |
| **Write a review** / **Edit your review** | 去写评价页；已经评过的话按钮会变成 Edit | 【Java】需要知道"我有没有评过这一项" |
| **AI summary** 区块（至少 3 则评价才出现） | 标题会像打字一样逐字出现 | 【AI】`GET /api/items/{id}/summary` → pros、cons、verdict |
| **Most helpful / Newest** | 评价排序 | 【Java】最好由后端排序，或前端自己排 |
| 评价卡上的 **Helpful · N** | 没登录：提示 `NotLoggedInException`。已登录：数字 +1，再按一次 -1，数字会滚动 | 【Java】`POST` 或 `DELETE /api/reviews/{id}/helpful`，每人每则只能投一次（`DuplicateVoteException`） |
| 评价卡上的 **Report**（自己的评价不会有这个按钮） | 没登录：`NotLoggedInException`。检举过了：`DuplicateReportException`。否则打开原因面板 | 见下面 |
| 检举原因 4 选 1（Insult or personal attack / Fake or spam review / Wrong place or course / Something else） | 选中会高亮 | 【纯前端】 |
| **Send report** | 没选原因：提示"Pick a reason"。成功：按钮变成"Reported"，这则评价进入审核台，但仍然公开 | 【Java】`POST /api/reviews/{id}/report`，body 带 reason |
| **Cancel**（检举面板） | 关闭面板 | 【纯前端】 |
| **Write the first review**（没有评价时） | 去写评价页 | 【纯前端】 |
| 右侧 By criterion、Score by semester（政党才有） | 只是显示 | 【Java】各项平均分；政党要每学期分数 |

### 5. 搜索页 `#search`

| 控件 | 点下去会怎样 | 后端要做什么 |
|---|---|---|
| 搜索框 | 边打字边搜项目名称、facts 和评价内容 | 【Java】`GET /api/search?q=` |
| 建议词药丸（WIX1002 / KK12 / nasi lemak / Library / Party B / sockets，框是空的时候才有） | 用这个词搜索 | 【纯前端】 |
| "N party results are hidden" 里的 **Sign in** | 去登录，登录后回到搜索页 | 【Java】访客搜索要排除政党 |
| 结果方块和评价卡 | 去详情页 | 【纯前端】 |
| **Suggest it**（找到评价、但没有同名项目时） | 去 `#suggest`，名称已填好 | 见建议流程 |
| **Suggest "xxx"**（完全搜不到时） | 同上 | 见建议流程 |
| **Clear search** | 清空搜索框 | 【纯前端】 |

### 6. 选择项目 `#pick`（要登录）

| 控件 | 点下去会怎样 | 后端要做什么 |
|---|---|---|
| 搜索框 | 筛选所有项目 | 【纯前端】 |
| 项目方块（按 4 个分类分组） | 去 `#write-<ID>` | 【Java】所有项目的列表 |

### 7. 写评价 / 编辑评价 `#write-<ID>`（要登录）

| 控件 | 点下去会怎样 | 后端要做什么 |
|---|---|---|
| 返回药丸 ← 项目名 | 回详情页，草稿会丢掉 | 【纯前端】 |
| "You already reviewed this" 提示（已评过才会出现） | 说明现在是编辑模式，并显示 `DuplicateRatingException` | 【Java】已评过就走 `PUT`，不是 `POST` |
| **4 行星星**（1–5 星） | 鼠标移过时星星会浮起，上方显示 Poor / Below average / Okay / Good / Excellent；点下去的那颗会弹一下 | 【纯前端】 |
| **Courses 的前两行是文字选项**（Difficulty：Very easy → Very hard；Workload：Very light → Very heavy） | 选一个（存成 1–5） | 【Java】仍然存成 1–5，但**不计入课程总分**（只算 Usefulness 和 Teaching materials） |
| **留言框**（最多 600 字） | 右下角显示 `N / 500`；少于 10 或多于 500 会变红 | 【纯前端】 |
| **Choose photo / Change photo**（政党没有这个） | 选文件。不是图片：`InvalidImageException`。超过 2 MB：`PhotoTooLargeException`。成功会显示预览 | 【Java】照片会以 base64 一起送出，后端要再检查一次 |
| **Remove**（照片） | 移除照片 | 【纯前端】 |
| **Publish review** / **Save changes** | 按下面"提交流程"的顺序检查 | 【Java】+【AI】 |
| **Cancel** | 回详情页 | 【纯前端】 |
| **Demo: how to trigger each error**（可展开） | 告诉你怎么故意触发每一种错误（拍影片用） | 【纯前端】 |

### 8. 我的评价 `#me`（要登录）

| 控件 | 点下去会怎样 | 后端要做什么 |
|---|---|---|
| **Rate something** / **Moderation desk**（moderator 才有） | 切换页面 | 【纯前端】 |
| 每张卡上的 **Edit** | 去 `#write-<ID>`（编辑模式） | 【纯前端】 |
| 每张卡上的 **Delete** | 变成"Delete for good?"，再加 **Delete** 和 **Keep** 两个按钮 | 【纯前端】 |
| 确认 **Delete** | 删除评价，重新计算平均分和分布，提示"Review deleted" | 【Java】`DELETE /api/reviews/{id}`（只有作者或 Admin 能删，否则 `UnauthorizedActionException`），并把这则评价的 helpful 票一起删掉 |
| **Keep** | 取消删除 | 【纯前端】 |
| **Rate your first place**（还没有评价时） | 去 `#pick` | 【纯前端】 |
| **Your suggestions** 列表 | 状态有三种：Waiting for a moderator / Added · see it →（点了去新项目）/ Not added · 原因 | 【Java】`GET /api/me/suggestions` |
| **Suggest another** | 去 `#suggest` | 【纯前端】 |

### 9. 建议新增项目 `#suggest`（要登录）

| 控件 | 点下去会怎样 | 后端要做什么 |
|---|---|---|
| ← Search / Cancel | 回搜索页 | 【纯前端】 |
| "N left"（还能再送几个） | 只是显示，上限是 3 个等待中 | 【Java】`countWaiting(matric)` |
| **Section** 4 选 1（Course / Cafe / Study spot / Student party） | 选分类；下面的提示文字和 placeholder 会跟着变 | 【纯前端】 |
| **Name**（2–80 字） | 输入名称 | 【Java】再检查一次 |
| **Details**（选填，最多 200 字） | 输入地点、课程代码等等 | 【Java】存起来 |
| **Send to the moderators** | 检查顺序见下面的流程 | 【Java】`POST /api/suggestions` |
| Demo 提示（可展开） | 怎么触发每个错误 | 【纯前端】 |

### 10. 审核台 `#admin`（只限 moderator）

学生硬闯进来会看到"No permission"，并显示 `UnauthorizedActionException`。

| 控件 | 点下去会怎样 | 后端要做什么 |
|---|---|---|
| **To check** 列表 | 每张卡上有一个黄色标签：**Flagged by AI: 原因**，或 **Reported by a student: 原因 (still public)** | 【Java】`GET /api/admin/flagged`（AI 标记加上学生检举） |
| **Approve**（AI 标记的评价） | 评价公开，提示"Approved" | 【Java】`POST /api/admin/flagged/{id}` action=approve → status 改成 VISIBLE |
| **Keep**（被检举的评价） | 评价继续公开，从列表移除，提示"Kept" | 【Java】同一个 API，approve 表示"保留" |
| **Delete** | AI 标记的：直接丢掉。被检举的：从网站撤下。提示"Comment deleted"或"Review removed" | 【Java】action=delete，删除后存档 |
| **Suggestions** 列表（被要求最多次的排最前面，显示"Suggested by N students"） | — | 【Java】`GET /api/admin/suggestions` |
| 建议上的 **Add** | 页面滑到 Listings，表单自动填好分类和名称，上方出现提示条 | 【纯前端】 |
| 提示条上的 **Cancel** | 取消预先填入 | 【纯前端】 |
| 建议上的 **Not added** | 展开原因：Already listed / Not at UM / Not appropriate / Not enough detail | 【纯前端】 |
| 选原因后按 **Confirm** | 没选原因：`InvalidSuggestionException`。成功：状态改成 REJECTED，学生会在自己的页面看到原因 | 【Java】`POST /api/admin/suggestions/{id}` action=rejected, reason |
| 原因面板的 **Cancel** | 关闭面板 | 【纯前端】 |
| **Listings** 表单：Section 下拉 + Name + **Add listing** | 名字空白会提示"Name needed"。成功会产生新 ID（如 F005），出现在下面的表格里；如果是从建议过来的，那个建议会改成 ADDED | 【Java】`POST /api/admin/items`；从建议来的还要 `markAdded(suggestionId, itemId)` |
| Listings 表格（ID / Name / Section / Ratings / Score） | 只是显示 | 【Java】所有项目 |

### 11. 登录页 `#login`

| 控件 | 点下去会怎样 | 后端要做什么 |
|---|---|---|
| **左边翻转卡的正面**（校门照片加 3 张评价卡） | 点卡片任何地方，或按 Enter / 空格，会翻到背面。鼠标停在上面 1.4 秒（底部金色进度条会跑满）也会自动翻。第一次进来会轻轻晃一下，暗示可以翻 | 【纯前端】 |
| **背面**（Why we built this，3 个重点） | 点背面任何地方，或按 **← Back to reviews**，就翻回正面 | 【纯前端】 |
| 鼠标在卡上移动 | 卡片会微微倾斜，有一道光跟着鼠标走 | 【纯前端】 |
| **Matric no.**（已预先填 22102345） | 自动转成大写，规则是 1 个英文字母 + 7 个数字 | 【Java】`UserManager.isValidMatric` |
| **Password**（已预先填 demo1234） | — | 【Java】密码要 hash 后比对 |
| **Sign in** | 学号格式错：`InvalidMatricException`，红字出现在学号栏。学号或密码错：`InvalidLoginException`，红字出现在密码栏。成功：提示"Welcome back"，跳回原本的页面 | 【Java】`POST /api/login` → token、name、role |
| **Sign in as moderator (demo)** | 直接用 moderator 身份登入，不用密码 | 【Java】正式版要换成真正的 Admin 帐号登录 |
| Demo account（可展开） | 说明示范帐号 | 【纯前端】 |

### 12. 其他

| 控件 | 说明 |
|---|---|
| 照片来源页的每一行 | 在新分页打开 Wikimedia 上的原图 |
| 右下角提示框（toast） | 每个动作的结果都会出现在这里。错误的会显示 exception 名字，4.5 秒后消失；其他的 2.8 秒后消失 |
| 照片加载 | 先显示模糊的小图，载好再淡入；载不到就换成彩色色块，不会出现破图 |

---

## 三、端到端流程

### 流程 A：新生访客 → 遇到锁 → 登录 → 评价

1. 打开网站，进入 `#home`，看到扇形卡片。政党的评价不会出现在扇形里。
2. 点 **Courses**，选学院、科系、年级，再点一门课进入详情页，看分数和 AI 总结。
3. 按某则评价的 **Helpful**，会提示"Log in to vote"（`NotLoggedInException`）。
4. 点 **Parties**，看到锁定页"Party ratings are for UM students only"（`NotLoggedInException`）。
5. 按 **Sign in with your matric number**，前端会记下"登录后回到 `#cat-party`"。
6. 输入学号和密码。打错学号格式会出现 `InvalidMatricException`；学号或密码错会出现 `InvalidLoginException`。
7. 登录成功，自动回到 `#cat-party`，政党列表解锁了。
8. 打开某个政党，按 **Write a review**，打 4 行星、写留言（政党不能放照片，而且会以 Anonymous 显示），按 **Publish review**。
9. 成功后回到详情页，排序自动改成 Newest，看得到自己的评价（有"You"标签）。
10. 再按一次 **Edit your review**，进入编辑模式，按 **Save changes**。
11. 去头像菜单 → **Your reviews**，按 **Delete**，再按 **Delete** 确认，评价删除，分数重新计算。

### 流程 B：提交评价 → 校验 → AI 检查 → 审核台

按 **Publish review** 后，前端依照下面的顺序检查。**Java 也要照同样的顺序再检查一次**（参考 `ReviewManager.addReview` 的注解）：

1. 有一行没打星（不在 1–5）→ 这一行变红，弹出 `InvalidRatingException`，停止。
2. 留言去掉前后空白后少于 10 或多于 500 字 → 弹出 `InvalidCommentException`，停止。
3. 留言含有辱骂字（stupid、idiot、bodoh、sampah、trash、babi）→ 表单上方出现"Not published. AI moderation found an insult"，弹出 `InappropriateCommentException`，**不会存**。【AI】的 BLOCK
4. 留言含有严重指控字（corrupt、liar、penipu、scam、rasuah）→ **会存，但不公开**，送进审核台的 To check，标签是"Flagged by AI: Serious claim"。提示"Sent for review"。【AI】的 FLAG
5. 以上都没问题 → 公开（VISIBLE），平均分、分布和评价数量都会更新，提示"Published"或"Saved"。
6. Moderator 在 `#admin` 按 **Approve** → 评价公开；按 **Delete** → 评价丢掉。
7. 【Java】每一步改完都要用 `FileHandler` 写回 txt，重开程序后资料还在。

> 照片的检查（不是图片 → `InvalidImageException`；超过 2 MB → `PhotoTooLargeException`）在**选文件的当下**就做了。Java 在提交时要再检查一次。

### 流程 C：学生检举 → 审核台

1. 登录的学生在详情页按某则评价的 **Report**（自己的评价没有这个按钮）。
2. 选一个原因，按 **Send report**。没选原因会提示"Pick a reason"。
3. 按钮变成 **Reported**，评价**继续公开**。再按一次会出现 `DuplicateReportException`。
4. Moderator 在 `#admin` 看到"Reported by a student: 原因 (still public)"：
   - 按 **Keep** → 评价保留，从列表移除；
   - 按 **Delete** → 评价从网站撤下。

### 流程 D：搜不到 → 建议 → Moderator 处理

1. 在搜索页搜"KK3 Cafe"，什么都找不到，按 **Suggest "KK3 Cafe"**。
2. 没登录会先去登录，登录后自动回到建议表单，刚才打的名字还在。
3. 选 Section、确认 Name、可以加 Details，按 **Send to the moderators**。检查顺序：
   1. 没选分类 → `InvalidSuggestionException`
   2. 名称不是 2–80 字 → `InvalidSuggestionException`
   3. 网站上已经有这个项目（名称相同或课程代码相同）→ `DuplicateSuggestionException`，并附上该项目的连结
   4. 自己已经建议过同一个 → `DuplicateSuggestionException`
   5. 自己已经有 3 个在等待 → `TooManySuggestionsException`
   6. 别人已经建议过同一个 → 不会新增一笔，而是**把你的名字加进支持者**，提示"Added your name to it"
   7. 以上都不是 → 新增一笔 WAITING，提示"Sent to the moderators"
4. 自动跳去 `#me`，在 Your suggestions 看到"Waiting for a moderator"。
5. Moderator 在 `#admin`：
   - 按 **Add** → 表单自动填好 → 按 **Add listing** → 建议变成 ADDED，学生那边显示"Added · see it →"；
   - 按 **Not added** → 选原因 → **Confirm** → 学生那边显示"Not added · 原因"。

### 流程 E：登出

头像菜单 → **Log out** → 回首页，政党再次被锁。

---

## 四、分工对照

### Java Backend 要接住的

| 功能 | 对应的 class 或方法 | 规则 | 要 throw 的 exception |
|---|---|---|---|
| 登录、登出 | `UserManager.login`、`ApiServer.createSession` / `requireUser` | 学号是 1 个字母 + 7 个数字 | `InvalidMatricException`、`InvalidLoginException`、`NotLoggedInException` |
| 注册 | `UserManager.register` | 学号不能重复 | `DuplicateUserException` ⚠ **前端目前没有注册页面** |
| 浏览列表、详情、搜索 | `ItemManager` | 访客看不到政党 | `NotLoggedInException`、`ItemNotFoundException` |
| 新增或编辑评价 | `ReviewManager.addReview` / `editReview` | 每人每项一次（政党是每学期一次）、1–5 星、10–500 字、照片 ≤ 2 MB | `DuplicateRatingException`、`InvalidRatingException`、`InvalidCommentException`、`InvalidImageException`、`PhotoTooLargeException` |
| 删除评价 | `ReviewManager.deleteReview` | 只有作者或 Admin 能删 | `UnauthorizedActionException` |
| Helpful | `ReviewManager` 的投票 | 每人每则一票，可以收回 | `DuplicateVoteException` |
| 检举 | `ReviewManager` 的检举 | 每人每则只能检举一次 | `DuplicateReportException` |
| 审核台 | `flaggedReviews`、approve / delete | 只有 Admin | `UnauthorizedActionException` |
| 建议 | `SuggestionManager` | 最多 3 个等待中，不能重复 | `InvalidSuggestionException`、`DuplicateSuggestionException`、`TooManySuggestionsException` |
| 新增项目 | `ItemManager` 的新增 | 只有 Admin | `UnauthorizedActionException` |
| 资料存放 | 全部用**普通数组 + 计数器** | 满了会 throw | `StorageFullException` |
| 读写 txt | `FileHandler` | 每次改动后都要存；txt 某一行坏掉时要 throw | `DataFileException` |

### AI Engineer 要提供的

| 功能 | 方法 | 前端用在哪里 | 输出 |
|---|---|---|---|
| 留言审核 | `AIService.moderate(comment, category)` | 新增或编辑评价时 | `OK`；`FLAG: 原因`（存成 FLAGGED，进审核台，原因会显示在黄色标签上）；`BLOCK: 原因`（throw `InappropriateCommentException`，表单显示原因） |
| 政党更严格 | 同上，category = PARTY | 政党评价 | 批评表现可以，人身攻击不行 |
| AI 总结 | `AIService.summarise(item, averages, reviews)` | 详情页的 AI summary | `pros[]`、`cons[]`、`verdict`；评价少于 3 则不显示；AI 失败时回 null，前端显示"AI summary unavailable"（⚠ **前端还没做这个文字**） |
| 离线备用 | 没有 API key 时 | 拍影片的时候也要能跑 | moderate 用关键字判断；summarise 回 null |

### 目前前后端对不上的地方（要先讨论）

1. **前端用了 `InvalidInputException`**（检举没选原因、新增项目没填名字），**但 Java 没有这个 class**。建议改成用现有的 exception，或者新增这一个。
2. **前端没有注册页面**，所以 `DuplicateUserException` 在 GUI 上触发不了（拍影片的 E2 会少一个）。
3. **Moderator 登录是直接进去的**，没有检查密码；正式版要接 `POST /api/login`，role = ADMIN。
4. **分类名称不一样**：前端是 `course` / `cafe` / `spot` / `party`，Java 是 `COURSE` / `CAFE` / `STUDYSPOT` / `PARTY`，接的时候要转换。
5. **日期格式不一样**：前端显示"26 Nov 2026"，txt 存的是"2026-11-27"。
6. **照片格式**：前端接受 jpeg / png / webp / gif，Java 的错误讯息只写"JPG or PNG"。要统一。
7. **Admin 修改或删除项目**：API 有 `PUT` / `DELETE /api/admin/items`，但前端只有新增，没有编辑和删除的按钮。
8. **AI 总结失败**：前端还没有"AI summary unavailable"的画面。
9. **`StorageFullException` 和 `DataFileException`** 在 GUI 上触发不了，拍影片时要用终端画面展示。
