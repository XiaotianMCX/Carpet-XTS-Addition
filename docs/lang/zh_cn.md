# Carpet XTS Addition · 规则文档（简体中文）

> 所有规则默认均为原版行为，**只有显式开启后才会生效**。

---

## 分类说明

| 分类标签           | 含义                         |
|----------------|----------------------------|
| `XTS`          | Carpet XTS Addition分类      |
| `SURVIVAL`     | 生存玩法向，会改变生存模式下的可操作边界       |
| `COMMAND`      | 指令添加，给Minecraft增加指令        |
| `EXPERIMENTAL` | 实验性特性，语义与实现可能随版本调整，生产服请先测试 |
| `FEATURE`      | 游戏特性                       |

---

## 规则列表

### （创造模式飞行）creativeFlight

允许生存模式玩家像创造模式一样飞行。

持有**烟花火箭**并穿着**鞘翅**即可起飞，燃料消耗由 `creativeFlightFuelBase` 决定；没有燃料或鞘翅时立即掉落。

- 类型：`boolean`
- 默认值：`false`
- 选项：`false`，`true`
- 分类：`XTS`，`SURVIVAL`

---

### （创造飞行燃料基数）creativeFlightFuelBase

一支数量为 N 的烟花火箭，可提供 `creativeFlightFuelBase × (2 + N)` 游戏刻（gt）的飞行燃料。

举例（默认基数 10）：

- 1 级烟花 → 10 × 3 = **30 gt**（约 1.5 秒）
- 3 星烟花 → 10 × 5 = **50 gt**（约 2.5 秒）

- 类型：`int`
- 默认值：`10`
- 分类：`XTS`，`SURVIVAL`

---

### （创造飞行结束摔落有伤害）creativeFlightFallHasDamage

> 并非是 **飞行状态下跌落免疫摔伤**

开启创造飞行后，从高空跌落是否仍按原版规则计算摔落伤害。

- `true`（默认）：创造飞行关闭后，受到摔落伤害
- `false`：关闭后不免疫摔伤，注意这并不会免疫其他伤害来源。

与 `creativeFlight` 搭配食用。

- 类型：`boolean`
- 默认值：`true`
- 选项：`false`，`true`
- 分类：`XTS`，`SURVIVAL`

---

### （假人操控）fakePlayerControl

> 从 [`player control`](https://github.com/XiaotianNB666/playercontrol) 模组移植而来

控制玩家是否能操控假人。

#### 开启后

`/player <player> control`可以控制假人（真人玩家控制有一点问题）

- 类型：`String`
- 默认值：`false`
- 选项：`false`，`0`，`1`，`2`，`3`，`4`，`ops`
- 分类：`XTS`，`EXPERIMENTAL`

---

### （TP 指令集合）tpCommandCollection

启用与tp有关指令，如`/tpa` `/home` `/sethome` `/delhome` `/back` *(也许完成了)*

- 类型：`String`
- 默认值：`false`
- 选项：`false`，`0`，`1`，`2`，`3`，`4`，`ops`
- 分类：`XTS`，`COMMAND`

---

### (更好的纹饰) `betterArmorTrims`

~~Make armor trims great again.~~

当纹饰材料为**金**时，猪灵不会攻击玩家

- 类型：`boolean`
- 默认值：`true`
- 选项：`false`，`true`
- 分类：`XTS`，`SURVIVAL`

---

### (重载命令重载服务器配置) `reloadServerProperties`

使用`/reload`命令能重载`server.properties`中多数配置

- 类型：`boolean`
- 默认值：`true`
- 选项：`false`，`true`
- 分类：`XTS`，`COMMAND`，`FEATURE`

---

### (重启服务器命令) `restartServerCommand`

加入`/restart`命令。

只在独立服务器有效。

- 类型：`String`
- 默认值：`false`
- 选项：`false`，`0`，`1`，`2`，`3`，`4`，`ops`
- 分类：`XTS`，`COMMAND`

---

### (重启服务器脚本路径) `restartServerScriptPath`

重启脚本的路径。

警告：请确保这里填写的脚本路径是**可信的**！

- 类型：`String`
- 默认值：`none`
- 选项：`none`
- 分类：`XTS`

---

### (启用区域) `enableSections`

> 区域（Section）是本模组的一套“**按空间区域覆盖规则**”的框架：在世界里划出一块区域，让某些 Carpet 规则**只在这块区域内**取不同的值，区域外仍走全局规则。

开启后解锁 `/section` 指令，用于创建、管理区域，并为区域单独设置规则覆盖值。

- 类型：`boolean`
- 默认值：`false`
- 选项：`false`，`true`
- 分类：`XTS`，`EXPERIMENTAL`

---

## 区域（Section）详解

> 区域功能由 `enableSections` 总开关控制；关闭时 `/section` 指令不可用。

### 核心概念

- **区域（Section）**：世界中的一块空间范围，有唯一名称、形状、所属维度和显示颜色。
- **形状**：支持两种——
    - `aabb`：轴对齐长方体，由两个对角坐标 `from`、`to` 决定；
    - `sphere`：球体，由球心 `center` 和半径 `radius` 决定。
- **维度**：每个区域只作用于创建时所在的维度，跨维度不生效。
- **优先级（priority）**：数值越小优先级越高；坐标落在多个区域时，取优先级最高（数值最小）的区域值。通过指令创建的区域优先级固定为 `10`（目前无指令修改；重叠限制下一般不会出现同点多区域）。
- **重叠限制**：新建区域不允许与同维度已有区域有公共体积（长方体与球体也按相交判定），相交会报错 `Section overlaps an existing section`。
- **规则覆盖**：区域只能覆盖“已注册为可区域化”的规则；未设置的规则回退到全局 Carpet 规则值。

### 可区域化的规则

并非所有规则都能按区域覆盖，只有被**注册**过的规则才可以。当前内置支持：

| 规则 | 说明 |
|------------------------------|--------------------------------|
| `creativeFlight` | 在区域内强制/覆盖创造飞行的开关 |

> 当安装了 **carpet-tis-addition** 时，额外注册 TIS 的规则：
>
> | 规则                    | 说明              |
> |-----------------------|-----------------|
> | `observerNoDetection` | 在区域内让侦测器不响应方块变化 |

### `/section` 指令

> 需要 `enableSections` 为 `true`。`create`、`remove`、`render`、`rule` 设置、`refresh all` 需要权限等级（默认 `2`）；`list`、`info`、`rule` 查询、`refresh` 任何人都可用。

| 指令                                                        | 说明                         |
|-----------------------------------------------------------|----------------------------|
| `/section create aabb <name> <from> <to> [color]`         | 创建长方体区域（两点自动取最小/最大角）       |
| `/section create sphere <name> <center> <radius> [color]` | 创建球体区域（半径 0.1~100000）      |
| `/section remove <name>`                                  | 删除区域，同时移除其规则覆盖             |
| `/section list`                                           | 列出所有区域及其形状                 |
| `/section info <name>`                                    | 查看区域的形状、维度、渲染与已设规则         |
| `/section render`                                         | 查看当前玩家生效的区域渲染数量            |
| `/section render <name> on\|off`                          | 设置区域渲染显隐（仅影响当前玩家；需玩家执行）    |
| `/section render <name> color <color>`                    | 修改区域渲染颜色（需玩家执行）            |
| `/section rule <name> <rule> [value]`                     | 查看/设置区域规则覆盖值（省略 value 为查询） |
| `/section refresh`                                        | 刷新当前玩家的区域渲染                |
| `/section refresh all`                                    | 重新加载所有玩家的区域渲染              |

- `name` 只能是一个单词（不含空格）；`from`/`to`/`center` 为坐标参数，支持 `~ ~ ~` 等相对写法。
- `color` 使用 Minecraft 颜色参数（原版颜色名，如 `red`、`blue`）。
- 渲染颜色默认为 `0x40FFFFFF`（半透明白，ARGB）。
- 区域维度取**创建者所在维度**。
- 常见报错：`Section already exists`（重名）、`Section not found`（不存在）、`Rule not found`（规则不可区域化）、`Section overlaps an existing section`（重叠）、`This command can only be used by a player`（需玩家）。

### 数据存储

- 区域**形状数据**随存档保存（存于主世界的 `SectionSavedData`）。
- 区域**规则覆盖**保存在 `<世界目录>/sections/<name>.conf`，格式为每行 `规则=值`：

```properties
creativeFlight=true
```

- 值按 `true/false` → 整数 → 小数 → 字符串的顺序解析。
- `.conf` 可手动编辑，改完用 `/section rule <name> <rule>` 查询确认；`/section refresh all` 只刷新渲染，不会重读配置。
- 用 `/section remove` 删除区域时会一并移除对应的规则覆盖。

### 使用示例

在出生点划一块区域，只允许在这里创造飞行：

```mcfunction
/carpet enableSections true
/section create aabb spawn ~-10 ~ ~-10 ~10 ~20 ~10 blue
/section rule spawn creativeFlight true
/section render spawn on
```

区域外 `creativeFlight` 仍按全局规则（默认关闭）生效。