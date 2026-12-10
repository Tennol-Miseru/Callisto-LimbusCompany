# Callisto — Limbus Company: The Ring Finger

**Callisto** is an unofficial Minecraft mod inspired by *Limbus Company*. It brings the Ring Finger's Callisto, his weapon **Tibia**, and a set of combat abilities and Ring Finger-themed entities into Minecraft.

| | |
|---|---|
| **Mod version** | `0.3.37` |
| **Minecraft** | Java Edition `1.21.1` |
| **Mod loader** | Fabric |
| **Author** | Miseru |
| **Mod ID** | `callisto` |

## What the mod adds

### Tibia — A Lifework

Tibia is a custom animated weapon with a six-step melee sequence. The combo moves through alternating slashes, a downward strike, an impalement, an enlarged-blade attack, and a final throw. The weapon has dedicated first-person and third-person action animations.

Tibia also grants access to the following skills:

- **Jump Slam** — leap forward and bring Tibia down in a heavy landing attack.
- **Human Theatre** — impale a nearby living target on a summoned bone spike and hold it in place temporarily.
- **Human Apparatus** — gather red threads before a field of bone spikes erupts around the wielder.
- **We Deeply Love Blood and Flesh** — apply Strength, Speed and Resistance to a target, or to yourself when using the alternate input.

### Callisto and the Ring Finger

- **Callisto** — a combat-capable NPC equipped with Tibia, his hat and his robe. He uses Tibia's attacks and skills in combat.
- **Callisto Spawn Egg** — add Callisto to a world through the Spawn Eggs item group.
- **Critique summon** — send one of the supported art grades (`F-` through `A+`) as a chat message to summon a Callisto master. He responds to the submitted grade with individual feedback. The player who summoned him is not selected as a target unless they attack him.
- **Ring Automanikins** — eligible hostile and neutral mobs defeated with Tibia can be converted into allied automanikins. They follow their owner and fight alongside them. A defeated automanikin releases an Automatic Crawler.
- **Callisto's reinforcements** — Callisto summons a group of Ring Finger bodyguards as his health falls through successive thresholds.

### Equipment and decoration

- **Callisto Hat** — wearable head equipment with a custom model.
- **Callisto Robe** — wearable chest equipment with a custom model.
- **Ring Finger Body Pie Artwork** — a decorative placeable artwork block.

The artwork is crafted shapelessly with **Tibia + one item from the `callisto:meats` item tag**. Tibia is returned as the crafting remainder.

## Controls

The controls below are the defaults. They can be rebound in **Options → Controls → Callisto**. Tibia must be held in the main hand to use its player skills.

| Input | Action |
|---|---|
| **Left Click** | Advance Tibia's six-step melee combo. |
| **Right Click** | Perform Jump Slam. |
| **Shift + Right Click** on a living entity | Use Human Theatre on that target. |
| **Hold V** | Charge and activate Human Apparatus. |
| **P** | Use We Deeply Love Blood and Flesh on the living entity under your crosshair. |
| **Shift + P** | Apply We Deeply Love Blood and Flesh to yourself. |
| **G** | Toggle automatic Ring Automanikin creation. |

Automatic automanikin creation is enabled by default. While holding Tibia, press **G** to switch it off or on.

## Installation

1. Install **Minecraft Java Edition 1.21.1** with **Fabric Loader**.
2. Make sure **Java 21 or newer** is selected by your launcher.
3. Download the Callisto release JAR and the required dependencies listed below.
4. Place Callisto and its dependencies in the instance's `mods` folder.
5. Launch the Fabric 1.21.1 profile.

### Required dependencies

| Dependency | Required version |
|---|---|
| Minecraft | `1.21.1` |
| Java | `21` or newer |
| Fabric Loader | `0.19.3` or newer |
| Fabric API | `0.116.18+1.21.1` (version used by this source build) |
| GeckoLib for Fabric | `4.9.3` or newer, for Minecraft `1.21.1` |

Downloads: [Fabric Loader](https://fabricmc.net/use/), [Fabric API](https://modrinth.com/mod/fabric-api), [GeckoLib](https://modrinth.com/mod/geckolib).

### Optional animation integrations

The following are suggested integrations in `fabric.mod.json`; they are not required for Callisto to load:

- [Player Animation Library (PAL)](https://modrinth.com/mod/player-animation-library) — version `1.1.6` or newer.
- [First Person PAL Expansion (FP-PAL)](https://modrinth.com/mod/fp_pal) — optional integration; install PAL as well if you use this add-on.

## Building from source

### Build environment

- JDK 21
- Gradle 8.14.6
- Minecraft `1.21.1`
- Yarn mappings `1.21.1+build.3`
- Fabric Loader `0.19.3`
- Fabric API `0.116.18+1.21.1`
- GeckoLib Fabric `4.9.3`

This repository does not include the Gradle Wrapper. Install Gradle `8.14.6`, open a terminal in the repository root, and run:

```bash
gradle clean build
```

The remapped mod JAR will be generated in:

```text
build/libs/Callisto-limbuscompany-0.3.37.jar
```

## Source layout

```text
src/main/java/                  Mod logic, combat, entities, networking and rendering
src/main/resources/assets/      Models, animations, textures, sounds and translations
src/main/resources/data/        Recipes, item tags and loot data
build.gradle                    Fabric Loom build configuration
gradle.properties               Minecraft, mappings, loader and dependency versions
settings.gradle                 Gradle project configuration
```

## Disclaimer and third-party asset notices

This project is distributed under its own custom, restrictive terms. Read [LICENSE.md](LICENSE.md) for the permissions and restrictions that apply to this repository and its release builds.

### Unofficial fan project

Callisto is an **unofficial, fan-made Minecraft mod inspired by *Limbus Company***.

It is not affiliated with, associated with, sponsored by, authorized by, endorsed by or approved by Project Moon, Mojang AB, Microsoft, Fabric, GeckoLib or any of their affiliates. No official relationship or endorsement is claimed.

All third-party names, trademarks, characters, settings, designs, artwork, audio, voices, game assets and other intellectual property remain the property of their respective rights holders. The project does not claim ownership of those materials or imply that their inclusion constitutes authorization from the relevant rights holders.

### Third-party assets and provenance

This source package retains runtime resources required by the mod, including Geo models, animation definitions, textures, item and block models, translations, sound definitions, voice recordings and sound effects.

The supplied source archive does **not** include a complete per-file manifest identifying the original creator, source URL and redistribution permission for every retained image, model, voice recording or sound effect. Accordingly:

- not every retained asset is represented as an original work by Miseru;
- this repository grants no separate license or redistribution permission for third-party assets;
- rights in third-party assets remain with their respective owners;
- the presence of an asset in this repository does not mean it may be independently extracted, reused or redistributed.

The build also depends on external libraries, including Fabric Loader, Fabric API and GeckoLib. Those libraries are not relicensed by this project; their code and licenses remain with their respective maintainers and rights holders.

This notice records only the provenance information that can be supported by the supplied source archive. It is not a legal clearance, warranty of ownership, or guarantee that every third-party asset has been independently licensed for redistribution.

For rights questions or attribution corrections, contact the project author before reusing or redistributing any material. Materials may be removed, replaced or disabled in response to rights-holder concerns.

### Warranty and liability

The project is provided **“AS IS”**, without warranties or guarantees of any kind, express or implied, including fitness for a particular purpose, merchantability, non-infringement, compatibility or uninterrupted operation. To the maximum extent permitted by applicable law, the author is not liable for damages, data loss, world corruption, mod conflicts or other consequences arising from the use, installation or distribution of the project.
---

# Callisto —《边狱公司》环指模组

**Callisto** 是一款受《边狱公司》（*Limbus Company*）启发的非官方 Minecraft 同人模组，将环指的卡利斯托、武器「提比娅」以及相关战斗技能和环指单位加入 Minecraft。

| | |
|---|---|
| **模组版本** | `0.3.37` |
| **Minecraft 版本** | Java Edition `1.21.1` |
| **模组加载器** | Fabric |
| **作者** | Miseru |
| **模组 ID** | `callisto` |

## 模组内容

### 武器：一生之作「提比娅」

提比娅拥有六段连续攻击：左右挥砍、下劈、贯穿、刀刃膨胀，以及最后的投掷攻击。模组为武器动作提供了独立的第一人称和第三人称动画。

提比娅还可以使用以下技能：

- **跳跃劈砍**：向前跃起，并以提比娅进行重击。
- **人体观剧**：将附近的生物刺在召唤出的骨刺上，并短暂固定目标。
- **人体装置**：聚集红线，随后在使用者周围召唤一片骨刺。
- **我们深爱着血与肉**：为目标施加力量、速度和抗性效果；使用另一种输入方式可以对自己施放。

### 卡利斯托与环指单位

- **卡利斯托**：装备提比娅、帽子和长袍的战斗 NPC，会在战斗中使用提比娅的攻击与技能。
- **卡利斯托刷怪蛋**：可通过创造模式的刷怪蛋物品栏召唤卡利斯托。
- **评分召唤**：在聊天栏单独发送 `F-` 至 `A+` 范围内的评分，即可召唤卡利斯托大师。他会针对评分给出对应反馈。召唤者不会被他主动选为攻击目标，但主动攻击他仍会引发反击。
- **环指自动人偶**：使用提比娅击败符合条件的敌对或中立生物，可以将其转化为友方自动人偶。人偶会跟随主人并协助战斗；人偶死亡后会生成自动爬行者。
- **卡利斯托的援军**：卡利斯托的生命值下降至不同阶段时，会召唤环指护卫。

### 装备与装饰

- **卡利斯托的帽子**：带有独立模型的可穿戴头部装备。
- **卡利斯托的长袍**：带有独立模型的可穿戴胸部装备。
- **环指人体派艺术品**：可放置的装饰性建筑方块。

人体派艺术品使用无序合成：**提比娅 + 一个属于 `callisto:meats` 物品标签的物品**。合成后会返还提比娅。

## 操作方式

以下为默认按键，可在 **选项 → 控制 → Callisto** 中重新绑定。玩家使用提比娅技能时，必须将提比娅持于主手。

| 按键 | 功能 |
|---|---|
| **鼠标左键** | 推进提比娅六段连续攻击。 |
| **鼠标右键** | 发动跳跃劈砍。 |
| **Shift + 鼠标右键**（对准生物） | 对目标发动人体观剧。 |
| **按住 V** | 蓄力并发动人体装置。 |
| **P** | 对准准星下的生物发动「我们深爱着血与肉」。 |
| **Shift + P** | 对自身发动「我们深爱着血与肉」。 |
| **G** | 开关自动制作环指自动人偶的功能。 |

自动制作人偶功能默认开启。手持提比娅时按 **G** 可以关闭或重新开启。

## 安装

1. 安装 **Minecraft Java Edition 1.21.1** 和 **Fabric Loader**。
2. 确保启动器使用 **Java 21 或更高版本**。
3. 下载 Callisto 发布版 JAR，以及下方列出的必需前置。
4. 将 Callisto 和所有必需前置放入游戏实例的 `mods` 文件夹。
5. 使用 Fabric 1.21.1 配置启动游戏。

### 必需前置

| 前置 | 版本要求 |
|---|---|
| Minecraft | `1.21.1` |
| Java | `21` 或更高版本 |
| Fabric Loader | `0.19.3` 或更高版本 |
| Fabric API | `0.116.18+1.21.1`（本源码构建使用的版本） |
| GeckoLib Fabric | `4.9.3` 或更高版本，适用于 Minecraft `1.21.1` |

下载地址：[Fabric Loader](https://fabricmc.net/use/)、[Fabric API](https://modrinth.com/mod/fabric-api)、[GeckoLib](https://modrinth.com/mod/geckolib)。

### 可选动画兼容组件

以下组件在 `fabric.mod.json` 中标记为建议安装，并非模组运行的必需前置：

- [Player Animation Library（PAL）](https://modrinth.com/mod/player-animation-library)：`1.1.6` 或更高版本。
- [First Person PAL Expansion（FP-PAL）](https://modrinth.com/mod/fp_pal)：可选扩展；使用该扩展时也需要安装 PAL。

## 从源码构建

### 构建环境

- JDK 21
- Gradle 8.14.6
- Minecraft `1.21.1`
- Yarn mappings `1.21.1+build.3`
- Fabric Loader `0.19.3`
- Fabric API `0.116.18+1.21.1`
- GeckoLib Fabric `4.9.3`

本仓库不包含 Gradle Wrapper。安装 Gradle `8.14.6` 后，在仓库根目录打开终端并执行：

```bash
gradle clean build
```

构建生成的模组 JAR 位于：

```text
build/libs/Callisto-limbuscompany-0.3.37.jar
```

## 源码目录

```text
src/main/java/                  模组逻辑、战斗、实体、网络通信与渲染
src/main/resources/assets/      模型、动画、贴图、音效与语言文件
src/main/resources/data/        合成配方、物品标签与战利品数据
build.gradle                    Fabric Loom 构建配置
gradle.properties               Minecraft、映射、加载器与依赖版本
settings.gradle                 Gradle 项目配置
```

## 免责声明与第三方素材声明

本项目采用自定义限制性许可。有关本仓库及其发布版本的具体使用权限和限制，请阅读独立的 [LICENSE.md](LICENSE.md)。

### 非官方同人作品声明

Callisto 是一款**受《边狱公司》（Limbus Company）启发的非官方 Minecraft 同人模组**。

本项目与 Project Moon、Mojang AB、Microsoft、Fabric、GeckoLib 或其关联方不存在隶属、合作、赞助、授权、认可或背书关系。本项目不宣称获得任何官方认可。

所有第三方名称、商标、角色、设定、设计、美术、音频、语音、游戏素材及其他知识产权均归其各自权利人所有。本项目不主张拥有上述第三方素材，也不暗示相关素材的使用已经获得权利人的授权。

### 第三方素材与来源说明

本精简源码包保留了模组运行所需资源，包括 Geo 模型、动画定义、贴图、物品与方块模型、语言文件、声音定义、角色语音录音及音效。

用户提供的原始源码包**没有包含完整的逐文件素材清单**，无法逐项确认每一张图片、模型、语音录音或音效的原始创作者、来源网址及再分发许可。因此：

- 本项目不将所有保留素材都声明为 Miseru 的原创作品；
- 本仓库不向使用者授予任何第三方素材的独立许可或再分发许可；
- 第三方素材的相关权利仍归各自权利人所有；
- 某项素材出现在本源码包中，不代表该素材可以被独立提取、复用或再次分发。

本项目的构建还依赖 Fabric Loader、Fabric API 和 GeckoLib 等外部库。这些库不受本项目许可重新授权，其代码和许可仍归各自维护者及权利人所有。

本声明仅记录用户提供的源码包能够支持的来源信息，不构成法律意义上的权利清理、所有权保证，也不保证每项第三方素材均已获得独立再分发许可。

如需核对素材权利或更正署名，请在复用或再分发任何素材前联系项目作者。如权利人提出疑虑，相关素材可能被移除、替换或停用。

### 免责声明与责任限制

本项目按**“现状”（AS IS）**提供，不作任何明示或默示的保证，包括但不限于特定用途适用性、适销性、不侵权性、兼容性或持续运行保证。在适用法律允许的最大范围内，作者不对因使用、安装或分发本项目而产生的损害、数据丢失、存档损坏、模组冲突或其他后果承担责任。
