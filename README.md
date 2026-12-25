# StudentManagementSystem

受講生と、受講しているコース、申込状況を管理する REST API です。自動テスト、GitHub Actions による CI/CD、Terraform による AWS 環境の構築まで行っています。

## デモ

Swagger UI から、登録、検索、コースの追加と削除、申込状況の変更を実行した様子です。400、404、409 のエラー応答も確認できます。

<img width="1000" alt="Swagger UI で API を順に実行するデモ" src="https://github.com/user-attachments/assets/8cc74c85-53d3-4bb7-b6a1-f5c163828138" />

<details>
<summary>動画で見る (一時停止、早送り、全画面表示ができます)</summary>

https://github.com/user-attachments/assets/c35105ee-e934-40ea-81f3-f6cc2cdcf636

</details>

## 目次
- [デモ](#デモ)
- [使用技術](#使用技術)
- [API 一覧](#api-一覧)
- [主な仕様](#主な仕様)
- [設計](#設計)
- [テーブル定義](#テーブル定義)
- [セットアップと起動](#セットアップと起動)
- [テスト](#テスト)
- [CI/CD](#cicd)
- [AWS 環境の構築と削除](#aws-環境の構築と削除)
- [今後の課題](#今後の課題)

## 使用技術

| 分類 | 技術 |
|---|---|
| 言語 | Java 21 |
| フレームワーク | Spring Boot 4.1.2 (Spring MVC、Bean Validation) |
| O/R マッパー | MyBatis (SQL は XML に記述) |
| データベース | MySQL (テストでは H2) |
| API 仕様書 | springdoc-openapi (Swagger UI) |
| テスト | JUnit 5、Mockito、MockMvc |
| ビルド | Gradle |
| CI/CD | GitHub Actions |
| 実行環境 | AWS (EC2、RDS) |
| インフラ管理 | Terraform |

## API 一覧

| メソッドとパス | 内容 | 主なエラー |
|---|---|---|
| `GET /studentList` | 受講生の一覧取得 (条件検索) | 400 |
| `GET /student/{id}` | 受講生の詳細取得 | 400、404 |
| `POST /registerStudent` | 受講生の新規登録 | 400 |
| `PUT /updateStudent` | 受講生の更新 (論理削除を含む) | 400、404 |
| `POST /students/{studentId}/courses` | 受講生へのコース追加 | 400、404、409 |
| `PUT /students/{studentId}/courses/{courseId}/status` | 申込状況の変更 | 400、404 |
| `DELETE /students/{studentId}/courses/{courseId}` | コースの削除 | 400、404 |

アプリの起動後、Swagger UI (`http://localhost:8080/swagger-ui.html`) で詳しい仕様の確認と試し実行ができます。

### 検索条件

例: `GET /studentList?name=山田&minAge=20&status=IN_PROGRESS`

| パラメータ | 一致の仕方 |
|---|---|
| `name`、`kanaName`、`courseName` | 部分一致 |
| `area`、`sex` | 完全一致 |
| `minAge`、`maxAge` | 何歳以上、何歳以下 (片方だけでも指定可能) |
| `status` | 完全一致 (`TEMPORARY`、`CONFIRMED`、`IN_PROGRESS`、`COMPLETED`) |

- 条件を指定しなければ全件を返します。空文字の条件は使いません。
- 複数の条件は、すべてに当てはまる受講生だけを返します。
- `courseName` と `status` を両方指定した場合は、同じ1つのコースで両方を満たす受講生を返します。
- コースで絞り込んでも、その受講生のすべてのコースと申込状況を返します。
- 該当者がいない場合と、`minAge` が `maxAge` より大きい場合は、空のリストを返します。
- 論理削除した受講生も結果に含みます。

## 主な仕様

### 申込状況

申込状況はコースと1対1で、コースを登録すると仮申込で作られます。

```mermaid
stateDiagram-v2
    direction LR
    state "仮申込 (TEMPORARY)" as T
    state "本申込 (CONFIRMED)" as C
    state "受講中 (IN_PROGRESS)" as P
    state "受講終了 (COMPLETED)" as D
    [*] --> T
    T --> C
    C --> P
    P --> D
```

- 途中の状態を飛ばして先へ進めることができます (例: 仮申込から受講中)。
- 前の状態には戻せません (400)。同じ状態への変更は成功します。

### 登録と更新
- ID はデータベースが自動で採番します。
- 新規登録とコース追加では、開始日時に現在の日時、終了日時に1年後が設定されます。
- 更新で変更できるコースの項目は、コース名だけです。申込状況は専用の API で変更します。
- 更新の対象に、存在しない受講生や別の受講生のコースが含まれる場合は 404 を返し、何も更新しません。
- 登録、更新、コースの追加と削除、申込状況の変更は、トランザクションで実行します。

### 削除
- 受講生は、更新時に `isDeleted` を `true` にする論理削除です。省略した場合は、今の値を変更しません。削除済みの受講生も、一覧と詳細で取得できます。
- 削除済みの受講生には、コースを追加できません (404)。
- コースは、申込状況と一緒にデータベースから削除します (物理削除)。

### 入力チェック

| 項目 | ルール |
|---|---|
| `name` | 必須、50文字以内 |
| `kanaName` | 必須、50文字以内、全角カタカナとスペース |
| `email` | 必須、50文字以内、メールアドレスの形式 |
| `nickname`、`area` | 50文字以内 |
| `age` | 0〜150 |
| `sex` | 10文字以内 |
| `remark` | 255文字以内 |
| `courseName` | 必須、50文字以内 |
| URL の ID | 1以上 |

同じ受講生に、同じ名前のコースを追加することはできません (409)。

### エラーの返し方

エラーは `GlobalExceptionHandler` でまとめて処理し、日本語のメッセージを文字列で返します。

```
受講生ID 9999 の受講生は見つかりません。
```

## 設計

```mermaid
flowchart LR
    Client[クライアント] -->|リクエスト| Controller[StudentController<br>受付と入力チェック]
    Controller --> Service[StudentService<br>業務処理]
    Service -->|データの取得と保存| Repository[StudentRepository<br>MyBatis]
    Repository -->|SQL| DB[(MySQL)]
    Service -->|一覧の組み立て| Converter[StudentConverter<br>3つの一覧を<br>受講生ごとにまとめる]
```

図の矢印は呼び出しの向きです。`StudentConverter` はデータベースにアクセスせず、一覧検索のときに、Repository が別々に返した3つの一覧を `StudentDetail` の一覧にまとめます。

### 処理の流れ (一覧検索の例)

リクエストからレスポンスまでの流れです。実線は呼び出し、点線は結果の戻りを表します。

```mermaid
sequenceDiagram
    participant C as クライアント
    participant Co as StudentController
    participant S as StudentService
    participant R as StudentRepository
    participant V as StudentConverter

    C->>Co: GET /studentList
    Co->>S: 検索条件を渡す
    S->>R: 受講生、コース、申込状況を取得
    R-->>S: 3つの一覧
    S->>V: 3つの一覧を渡す
    V-->>S: StudentDetail の一覧
    S-->>Co: StudentDetail の一覧
    Co-->>C: 200 (JSON)
```

### クラスの役割

| クラス | 役割 |
|---|---|
| `StudentController` | リクエストの受付と入力チェック |
| `StudentService` | 業務処理とトランザクション管理 |
| `StudentRepository` | データベース操作 (SQL は `mapper/studentRepository.xml`) |
| `StudentConverter` | 受講生、コース、申込状況の組み合わせ |
| `Student`、`StudentCourse`、`StudentCourseStatus` | 各テーブルの1行に対応するデータ |
| `StudentDetail` | 受講生1人分の情報、コース、申込状況をまとめた、API でやり取りする形 |
| `GlobalExceptionHandler` | 例外をエラーレスポンスに変換 |

検索は MyBatis の動的 SQL で、指定された条件だけを追加します。コースと申込状況の条件は `EXISTS` で調べるため、同じ受講生が重複して返ることはありません。

## テーブル定義

```mermaid
erDiagram
    students ||--o{ students_courses : "受講する"
    students_courses ||--o| students_courses_status : "申込状況を持つ"
    students {
        int id PK
        varchar name
        varchar kana_name
        varchar nickname
        varchar email UK
        varchar area
        int age
        varchar sex
        text remark
        boolean is_deleted
    }
    students_courses {
        int id PK
        int student_id FK
        varchar course_name
        timestamp course_start_at
        timestamp course_end_at
    }
    students_courses_status {
        int id PK
        int student_course_id FK,UK
        varchar status
    }
```

```sql
CREATE TABLE students (
  id INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(50) NOT NULL,
  kana_name VARCHAR(50) NOT NULL,
  nickname VARCHAR(50),
  email VARCHAR(50) NOT NULL UNIQUE,
  area VARCHAR(50),
  age INT,
  sex VARCHAR(10),
  remark TEXT,
  is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE students_courses (
  id INT AUTO_INCREMENT PRIMARY KEY,
  student_id INT NOT NULL,
  course_name VARCHAR(50) NOT NULL,
  course_start_at TIMESTAMP,
  course_end_at TIMESTAMP,
  UNIQUE (student_id, course_name),
  FOREIGN KEY (student_id) REFERENCES students (id)
);

CREATE TABLE students_courses_status (
  id INT AUTO_INCREMENT PRIMARY KEY,
  student_course_id INT NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'TEMPORARY',
  UNIQUE (student_course_id),
  FOREIGN KEY (student_course_id) REFERENCES students_courses (id)
);
```

## セットアップと起動

### 必要なもの
- JDK 21
- MySQL (`localhost:3306`、ユーザー `root`)

### 手順

[1] リポジトリを取得します。

```bash
git clone https://github.com/hmasu158648/StudentManagementSystem.git
cd StudentManagementSystem
```

[2] MySQL にデータベースを作成し、[テーブル定義](#テーブル定義)の SQL を実行します。

```sql
CREATE DATABASE student_management;
USE student_management;
```

[3] 環境変数 `DB_PASSWORD` に MySQL のパスワードを設定して、起動します。

```powershell
# Windows (PowerShell)
$env:DB_PASSWORD = "あなたのパスワード"
.\gradlew.bat bootRun
```

```bash
# macOS / Linux
export DB_PASSWORD="あなたのパスワード"
./gradlew bootRun
```

### リクエスト例

受講生の登録 (`POST /registerStudent`)

```json
{
  "student": {
    "name": "山田 太郎",
    "kanaName": "ヤマダ タロウ",
    "nickname": "タロウ",
    "email": "taro@example.com",
    "area": "兵庫県",
    "age": 30,
    "sex": "男性",
    "remark": "特になし"
  },
  "studentCourseList": [
    { "courseName": "Javaコース" }
  ]
}
```

申込状況の変更 (`PUT /students/1/courses/1/status`)

```json
{ "status": "CONFIRMED" }
```

## テスト

```bash
./gradlew test
```

H2 とモックを使うため、MySQL がなくても実行できます。全111件です。

| テストクラス | 件数 | 主な内容 |
|---|---|---|
| `StudentControllerTest` | 37 | リクエストの受付、入力チェック、400、404、409 の応答 |
| `StudentRepositoryTest` | 37 | 検索、登録、更新、削除の SQL |
| `StudentServiceTest` | 22 | 業務処理、登録と削除の順番、例外時の動き |
| `ApplicationStatusTest` | 10 | 申込状況を変更できる組み合わせと、できない組み合わせ |
| `StudentConverterTest` | 4 | 受講生、コース、申込状況の組み合わせ |
| `ApplicationTests` | 1 | アプリの起動 |

## CI/CD

GitHub Actions ([`.github/workflows/JavaTest.yml`](.github/workflows/JavaTest.yml)) は、`main` への push と、`main` 向けのプルリクエストで実行します。変更が Markdown ファイルだけの場合は実行しません。

[1] テストの実行  
[2] 実行可能 JAR のビルド  
[3] JAR を EC2 へ転送 (scp)  
[4] EC2 上のサービスを再起動 (停止中の場合は起動)

- 接続情報は GitHub Secrets (`EC2_HOST`、`AWS_EC2_PRIVATE_KEY`) で管理します。
- [3] と [4] のデプロイは、リポジトリの変数 `DEPLOY_ENABLED` が `true` のときだけ実行します。EC2 を停止または削除している間は、テストとビルドだけを行います。
- デプロイが有効な間は、プルリクエストの時点でもデプロイまで実行します。

## AWS 環境の構築と削除

EC2、RDS、ネットワーク、セキュリティグループを Terraform ([`terraform/`](terraform)) で管理しています。使わないときは削除し、必要なときに同じ環境を作り直せます。

```mermaid
flowchart LR
    User[利用者] -->|8080番| EC2
    Dev[開発者のPC] -->|22番<br>自分のIPのみ| EC2
    subgraph VPC
        subgraph パブリックサブネット
            EC2[EC2<br>Spring Boot]
        end
        subgraph プライベートサブネット
            RDS[(RDS<br>MySQL)]
        end
        EC2 -->|3306番| RDS
    end
```

### 必要なもの
- Terraform 1.11 以上
- AWS CLI (認証情報を設定済みであること)
- 東京リージョンの EC2 キーペア `java-course-key` と、その秘密鍵 `~/.ssh/java-course-key.pem`

キーペアは Terraform の管理対象外です。環境を削除しても残ります。

### 準備 (初回のみ)

`terraform/terraform.tfvars.example` を `terraform.tfvars` という名前でコピーし、自分の IP アドレスと DB のパスワードを書きます。`terraform.tfvars` は Git の管理対象外です。

```powershell
cd terraform
terraform init
```

### 作成 (復元)

[1] `terraform` フォルダで、作成される内容を確認してから実行します。

```powershell
terraform apply
```

EC2 の初回起動時に、Java のインストール、環境変数とサービスの設定、テーブルの作成、初期データの登録を自動で行います。テーブルと初期データには、テスト用の [`schema.sql`](src/test/resources/schema.sql) と [`data.sql`](src/test/resources/data.sql) を使います。

[2] 表示された `deploy_commands` を、リポジトリの直下で上から順に実行し、アプリを配置します。

[3] 表示された `app_url` にアクセスし、受講生の一覧が返ることを確認します。

### 削除

```powershell
terraform destroy
```

- RDS のデータは完全に消えます。作り直すと、初期データの状態に戻ります。
- `terraform.tfstate` は、作成したリソースの記録です。失うと Terraform から削除できなくなるため、消さないでください。

### GitHub Actions でデプロイする場合

作り直すと EC2 の IP アドレスが変わるため、GitHub Secrets を更新します。また、デプロイの間だけ、SSH をすべての IP に開け、`DEPLOY_ENABLED` を `true` にします。

```powershell
gh secret set EC2_HOST --body (terraform output -raw ec2_public_ip)
terraform apply -var="allow_ssh_from_anywhere=true"
gh variable set DEPLOY_ENABLED --body true

# デプロイが終わったら、必ず閉じて、デプロイを無効に戻す
terraform apply
gh variable set DEPLOY_ENABLED --body false
```

### 困ったとき

| 状況 | 対応 |
|---|---|
| SSH で接続できない | 自分の IP が変わっていないか確認し、`terraform.tfvars` を直して `terraform apply` を実行する |
| アプリが起動しない | EC2 で `sudo cat /var/log/cloud-init-output.log` と `sudo journalctl -u StudentManagement` を確認する |
| 初期設定やテスト用 SQL の変更を反映したい | `terraform apply -replace="aws_instance.main"` で EC2 を作り直し、アプリを配置し直す。DB の既存のテーブルとデータは変わらない |

## 今後の課題
- ページングと並び替え
- 認証と認可
- 登録済みのメールアドレスを指定した場合の、専用のエラーメッセージ
- テストとデプロイのジョブの分離
