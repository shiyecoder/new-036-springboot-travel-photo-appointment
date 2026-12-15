# 基于SpringBoot+Vue的旅拍预约与修片交付管理系统

**项目编号** `NEW-036`  
**技术栈** Spring Boot / Vue / MySQL

需要源码、SQL 或配套资料，请通过[领取说明](https://github.com/shiyecoder/project-showcase/blob/main/GET-PROJECT.md)里的微信或抖音联系，发送「领取项目 NEW-036，基于SpringBoot+Vue的旅拍预约与修片交付管理系统」。具体材料以回复为准。

## 项目简介

把套餐、档期、订单、选片、修片任务、交付串成流水线，客户可实时看到修片进度，交付支持在线预览与水印保护，返工有次数限制。

旅拍从咨询到拿到成片要经历选套餐、定档期、拍摄、选片、修片、交付，周期长且跨地域。修片进度靠微信催，交付漏图、修图不满意返工，纠纷高发。

#### 适用角色

- **客户**　选套餐、预约档期、在线选片、查看修片进度、下载成片。
- **摄影师**　维护档期、接单、上传原片。
- **修图师**　领取修片任务、上传成片。

#### 核心功能

**预约与档期**

- **档期选择**　日历展示摄影师空闲。
- **定金锁定**　支付定金后档期不可被他人预约。

**选片与修片**

- **在线选片**　原片加水印预览，勾选精修。
- **加选**　超出套餐张数按张计费。
- **修片派单**　按修图师负载分配。
- **进度可见**　客户看到修图中/待确认。

- **在线预览**　成片带水印，确认后给原图。

#### 业务流程与规则

**核心业务流程**

客户选择套餐与拍摄城市，查看摄影师档期并预约。支付定金锁定档期，出行前补齐尾款。拍摄完成上传原片，通知客户选片。客户在线选片（套餐含精修张数）。修图师领取任务并上传成片，客户预览确认。确认后提供高清无水印下载，返工最多 2 次。

**关键业务规则**

档期被定金锁定后不可再被其他订单占用。加选张数超过套餐 50% 需店长确认。返工超过 2 次按每次 50 元收取。未确认成片前只提供带水印预览图。

#### 系统设计

- **分层约定**　Controller 只做参数校验与协议转换，业务规则全部落在 Service，Mapper 只负责数据访问。跨表事务在 Service 层用 @Transactional 声明，禁止在 Controller 中开启事务。

#### 业务数据

- **旅拍套餐**　相关记录包括套餐名、拍摄城市、拍摄天数、价格、精修张数、在售、下架。
- **摄影师**　相关记录包括姓名、常驻城市、风格、作品图、评分。
- **拍摄档期**　相关记录包括摄影师、日期、可约、已定、停用、占用订单。
- **拍摄订单**　相关记录包括订单号、客户、套餐、摄影师、拍摄日期、金额、待拍摄、已拍摄、选片中、修片中、已交付、已取消。
- **选片记录**　相关记录包括订单、选中原片 ID 列表、加选张数、加选费用、确认时间。
- **修片任务**　相关记录包括订单、修图师、成片文件、待领取、修图中、待确认、已确认、返工中、返工次数、交付时间。

#### 技术栈与数据关联

案例采用 Spring Boot、MyBatis-Plus、Vue 3、Element Plus 和 MySQL。前端按角色提供操作页面、详情和查询入口，后端集中处理数据校验和业务状态，数据库保存流程各阶段产生的记录。阅读项目时可以先用旅拍套餐、摄影师、拍摄档期定位核心数据，再对照页面操作前后的记录变化。查看业务页面时，可以把当前状态、提交人和处理结果放在一起核对。同一条记录从办理页面进入汇总查询之后，可以继续按对应业务条件回查详情，便于解释统计结果来自哪些操作。

## 界面截图

[![项目界面 1](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-036/01.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-036/01.jpg)
[![项目界面 2](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-036/02.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-036/02.jpg)

[![项目界面 3](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-036/03.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-036/03.jpg)
[![项目界面 4](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-036/04.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-036/04.jpg)

[![项目界面 5](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-036/05.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-036/05.jpg)
[![项目界面 6](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-036/06.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-036/06.jpg)

[![项目界面 7](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-036/07.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-036/07.jpg)
[![项目界面 8](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-036/08.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-036/08.jpg)

[![项目界面 9](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-036/09.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-036/09.jpg)
[![项目界面 10](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-036/10.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-036/10.jpg)

### 功能要点

- 预约与档期

- 选片与修片

- 交付与售后

### 演示视频

原项目包含演示视频。联系时发送「领取项目 NEW-036」，可一并询问对应视频。

[返回项目总目录](https://github.com/shiyecoder/project-showcase)
