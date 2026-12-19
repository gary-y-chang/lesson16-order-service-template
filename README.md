# order-service：Lesson 16 Part C 範例專案

一個最小的 Spring Boot 訂單 REST API，搭配 Dockerfile、Kubernetes YAML 與 GitHub Actions workflow，
用來實作 **本機 Minikube ＋ GitHub Self-hosted Runner** 的 CI/CD：

```
git push ──▶ GitHub Actions
               ├─ test   （GitHub 雲端 runner）mvn -B verify
               └─ deploy （你的電腦上的 self-hosted runner）
                    docker build → minikube image load → kubectl set image → rollout status
```

- Spring Boot 4.1.1 ・ Java 21 ・ Maven
- 不需要 Registry，也不需要把 KUBECONFIG 上傳到 GitHub

## 專案結構

```
order-service/
├─ .github/workflows/local-cd.yml   # CI/CD 流程（對應投影片 C.5）
├─ k8s/
│  ├─ deployment.yaml               # Deployment：image order:dev、readinessProbe（C.4）
│  └─ service.yaml                  # NodePort Service：minikube service order --url
├─ src/main/java/com/example/order/
│  ├─ OrderServiceApplication.java
│  ├─ Order.java / CreateOrderRequest.java
│  ├─ OrderService.java             # 記憶體保存訂單，不需資料庫
│  ├─ OrderController.java          # /api/orders
│  └─ InfoController.java           # /api/info：回報版本（commit SHA）與 Pod 名稱
├─ src/main/resources/application.yml
├─ src/test/java/.../OrderControllerTest.java   # CI 的守門員
├─ Dockerfile                       # 兩階段建置：Maven 編譯 → JRE 執行
└─ .dockerignore
```

## API

| 方法 | 路徑 | 說明 |
|---|---|---|
| GET | `/api/orders` | 列出所有訂單（啟動時預載 2 筆） |
| GET | `/api/orders/{id}` | 查詢單筆，找不到回 404 |
| POST | `/api/orders` | 建立訂單，body：`{"item":"磨豆機","quantity":1}`，回 201 |
| GET | `/api/info` | `{"service","version","pod"}`：確認叢集跑的是哪一次提交 |
| GET | `/actuator/health` | 健康檢查（readinessProbe 使用） |

---

## 步驟一：環境準備（投影片 C.2）

需要 Docker Desktop、minikube、kubectl、Git。**本機不需要安裝 JDK 或 Maven**，編譯在 Docker 裡完成。

**macOS**
```bash
# Docker Desktop：官網下載安裝並啟動
brew install minikube kubectl
minikube start --driver=docker
kubectl get nodes          # 顯示 Ready
```

**Windows（PowerShell）**
```powershell
winget install Docker.DockerDesktop      # 安裝時選 WSL2 後端，裝完啟動
winget install Kubernetes.minikube
winget install Kubernetes.kubectl
# 重新開啟 PowerShell 讓 PATH 生效
minikube start --driver=docker
kubectl get nodes          # 顯示 Ready
```

## 步驟二：建立 GitHub repo

1. 在 GitHub 建立 **私有（Private）** repo（self-hosted runner 不要接公開 repo）。
2. 確認 workflow 位於 `.github/workflows/local-cd.yml`。
   若你拿到的專案把它放在 `workflow/local-cd.yml`，先搬過去：
   ```bash
   # macOS
   mkdir -p .github/workflows && mv workflow/local-cd.yml .github/workflows/
   ```
   ```powershell
   # Windows PowerShell
   New-Item -ItemType Directory -Force .github\workflows | Out-Null
   Move-Item workflow\local-cd.yml .github\workflows\
   ```
3. 把本專案推上去：
   ```bash
   git init -b main
   git add .
   git commit -m "init order-service"
   git remote add origin https://github.com/<帳號>/<repo>.git
   git push -u origin main
   ```
   第一次 push 時 runner 還沒裝，deploy job 會停在 Queued，這是正常的；裝好 runner 後它會自動接手。

## 步驟三：安裝 Self-hosted Runner（投影片 C.3）

repo 的 **Settings → Actions → Runners → New self-hosted runner**，選作業系統與架構，
照頁面上的指令下載、解壓，執行 config 時加上 `--labels minikube`：

**macOS**
```bash
./config.sh --url https://github.com/<帳號>/<repo> --token <TOKEN> --labels minikube
./run.sh
```

**Windows（PowerShell）**
```powershell
./config.cmd --url https://github.com/<帳號>/<repo> --token <TOKEN> --labels minikube
./run.cmd
```

- token 有效期限 1 小時，過期就重新整理頁面取得新的。
- 用 **自己的帳號、在終端機前景執行**，runner 才讀得到你的 Minikube 與 `~/.kube/config`。
  Windows 不要選「裝成服務」：服務預設以系統帳號執行，會看不到你的 Minikube。
- 看到 `Listening for Jobs`，GitHub 頁面上 runner 狀態為 **Idle** 即完成。

## 步驟四：先手動部署一次（投影片 C.4）

兩個平台指令相同，在專案根目錄執行：

```bash
docker build -t order:dev .
minikube image load order:dev
kubectl apply -f k8s/
kubectl get pods            # 兩個 Pod 都是 Running、READY 1/1
```

**另開一個終端機**執行下面指令，它會印出網址（例如 `http://127.0.0.1:52341`）並佔住該視窗：

```bash
minikube service order --url
```

> Docker driver 在 macOS 與 Windows 上都需要這個通道，請保持該視窗開著。
> 它走的是 Service，滾動更新換掉 Pod 時也不會斷線。

用瀏覽器打開「網址＋`/api/info`」，應看到 `"version":"dev"`。

> 之後由 workflow 負責更新映像；只有 YAML 本身有改時才需要再手動 `kubectl apply -f k8s/`。
> （workflow 不做 apply，因為 apply 會把 image 改回 `order:dev`。）

## 步驟五：push，看它自動部署（投影片 C.5、C.7）

修改任一行程式（例如 `OrderService` 預載的品項），然後：

```bash
git commit -am "change seed data"
git push
```

- GitHub **Actions** 頁：`test` 在 GitHub 雲端跑，`deploy` 顯示你的 runner 名稱。
- 另開終端機觀察：
  ```bash
  kubectl get pods -w                    # 新舊 Pod 交替
  kubectl get deploy order -o wide       # IMAGES 欄應為 order:<本次 SHA>
  kubectl rollout history deploy/order
  ```
- 再打一次 `/api/info`，`version` 應該變成這次 commit 的 SHA。

呼叫 API 的指令（把 `URL` 換成 `minikube service order --url` 印出的網址）：

```bash
# macOS
URL=http://127.0.0.1:52341
curl $URL/api/orders
curl -X POST -H "Content-Type: application/json" \
     -d '{"item":"磨豆機","quantity":1}' $URL/api/orders
```
```powershell
# Windows PowerShell
$url = "http://127.0.0.1:52341"
Invoke-RestMethod "$url/api/orders"
Invoke-RestMethod "$url/api/orders" -Method Post -ContentType "application/json; charset=utf-8" -Body '{"item":"磨豆機","quantity":1}'
```

## 常見問題（投影片 C.7）

| 症狀 | 原因與處理 |
|---|---|
| deploy job 一直 Queued | runner 沒在執行，或 runner 沒有 `minikube` 標籤 |
| `ErrImagePull` / `ImagePullBackOff` | 映像沒 load 進 Minikube，或 tag 用了 `latest`；用 `minikube image ls` 檢查 |
| `kubectl` 連不到叢集 | Minikube 沒啟動（`minikube start`），或 runner 以別的帳號執行 |
| `docker: command not found` | Docker Desktop 沒開，或安裝後沒重開終端機與 runner |
| `rollout status` 逾時 | `kubectl describe pod <名稱>` 看事件；常見是 readinessProbe 一直失敗 |

## 收尾

- 在 runner 的終端機按 `Ctrl+C` 停止。
- 不再使用：`./config.sh remove --token <TOKEN>`（Windows：`./config.cmd remove --token <TOKEN>`），並到 Settings 確認 runner 已移除。
- 清理叢集：`kubectl delete -f k8s/`，或 `minikube delete`。
