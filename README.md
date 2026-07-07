# Expense Claim AI Agent - Deployment Kit v0.2

这是在 v0.1.1 三角色主链路基础上升级的 v0.2 部署包，新增并强化：
- draft / submitted snapshot / voucher validation summary
- workflow return comment / history panel
- action audit trail
- readonly / locking permissions
- Approver 审批前 snapshot validation 阻断
- Accounts 在 COMPLETED 后只读锁定

同时保留：
- Applicant 页面与 API
- Approver 页面与 API
- Accounts 页面与 API
- Spring Boot 后端
- React + Vite 前端
- 本地对象存储（附件不入库，仅存 metadata + storage_key）
- 异步分析任务
- PDF 文本提取 + 图片 OCR 接口骨架
- Attachment upload / list / delete / reanalyze
- AI suggestions read / apply
- Save Draft / Submit Claim
- Approve / Return
- Voucher workspace / Save Voucher / Complete Claim
- Demo claim 自举接口

## 项目结构
- `backend/` Spring Boot API
- `frontend/` React + Vite UI
- `docker-compose.yml` 可选 PostgreSQL
- `scripts/` 启动辅助脚本

## 快速启动

### 1) 启动后端
```bash
cd backend
mvn spring-boot:run
```
默认地址：`http://localhost:8080`

### 2) 启动前端
```bash
cd frontend
npm install
npm run dev
```
默认地址：`http://localhost:5173`

前端包含三个角色页签：
- Applicant
- Approver
- Accounts

## 默认运行模式
默认使用：
- H2 文件数据库
- 本地对象存储：`backend/data/object-storage`

## OCR 依赖
如需真正执行图片/PDF OCR，请在运行环境安装 `tesseract` 并确保命令在 PATH 中。

## PostgreSQL（可选）
```bash
docker compose up -d
```
然后设置环境变量：
- `APP_DB_URL=jdbc:postgresql://localhost:5432/expense_claim`
- `APP_DB_USERNAME=expense`
- `APP_DB_PASSWORD=expense`
- `APP_DB_DRIVER=org.postgresql.Driver`

## 已验证
- 后端 `mvn package` 通过
- 前端 `npm run build` 通过
- 后端启动通过
- Flyway `V3__claim_action_log.sql` 启动迁移通过
- Applicant 保存草稿 → Submit → Approver Return → Applicant 修订重提 → Approver Approve → Accounts Save Voucher → Complete 全链路接口冒烟通过
- COMPLETED 状态下 voucher 再编辑被正确阻止

## 当前范围
当前版本已包含 Applicant / Approver / Accounts 的基础运行时页面与 API，以及 v0.2 的 validation / history / audit / locking 能力。
