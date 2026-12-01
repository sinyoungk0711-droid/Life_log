# 라이프로그 (Lifelog)

모던한 개인 매거진 스타일의 **LIFE 블로그** 및 **개인화 피드백 AI 편집 비서** Android 애플리케이션입니다.  
별도의 로그인 없이도 앱을 열자마자 기기 내 로컬 저장소를 통해 모든 글쓰기와 AI 비서 기능을 바로 이용할 수 있으며, 필요할 때 Google 계정을 연결해 여러 기기 간 실시간 클라우드 동기화로 확장할 수 있습니다.

---

## 주요 기능

### 1. 로그인 없는 즉시 시작 & 선택적 Google 클라우드 연동
- **비로그인 로컬 모드 (기본)**: 로그인 절차 없이 즉시 글을 쓰고, 사진 AI 분석·문체 다듬기·AI 비서 대화·주간 리포트를 사용할 수 있습니다. 모든 데이터는 기기 내 **Room 데이터베이스**에 안전하게 보관됩니다.
- **선택적 Google 계정 연결**: 리포트 탭 또는 PC 화면 좌측 하단의 **Google 연결** 버튼으로 Google 계정을 연동하면 **Cloud Firestore** 기반 실시간 기기 간 동기화가 활성화됩니다.

### 2. AI 블로그 편집 비서 (Firebase AI Logic)
- **사진 AI 분석 & 초안 생성**: 별도의 저장소 권한 요청 없이 Android Photo Picker로 사진을 첨부하면 사진의 분위기에 어울리는 제목, 본문 초안, 기분 태그, 해시태그를 자동 생성합니다.
- **AI 문체 다듬기 & 제목·해시태그 추천**: *차분한 수필*, *감각적 매거진*, *솔직한 일기* 톤에 맞춰 문장을 정돈하고 제목 3가지와 해시태그 5개를 추천합니다.
- **개인화된 공감 & 회고 피드백**: 글을 저장할 때마다 최근 기록의 흐름까지 참고해 한 줄 요약, 공감 코멘트, 성찰 질문, 핵심 키워드를 생성합니다.
- **오늘의 글감 & 실시간 AI 비서 대화**: 매일 맞춤 글감을 제안하고, 과거 기록 맥락을 바탕으로 스트리밍 대화를 나눌 수 있습니다.
- **주간 라이프 리포트**: 최근 기록을 종합 분석해 주된 무드, 하이라이트, 다음 주 추천 글감을 한 호의 매거진 리포트로 발행합니다.

### 3. 모바일 · PC 스튜디오 화면 모드
- 화면 너비에 따른 **자동(반응형)** 전환뿐만 아니라 **모바일 모드**와 **PC 스튜디오 모드**를 수동으로 전환할 수 있습니다.
- PC 화면 모드에서는 좌측 내비게이션 사이드바, 아카이브 목록, 매거진 리더 뷰를 나란히 배치하며, 작성 중인 초안과 최근 읽던 글을 이어서 볼 수 있습니다.

### 4. 사용 설명서 & 에디토리얼 관리자 콘솔
- **사용 설명서**: 단계별 아코디언 매뉴얼과 빠른 글쓰기/AI 비서 이동 버튼을 제공합니다.
- **관리자 콘솔**: 매거진 상단 공지 배너, 추천 글감 풀, AI 비서 편집 톤 가이드라인을 설정할 수 있으며, Google 클라우드 모드에서는 팀원 UID 기반 관리자 권한 관리도 지원합니다.

---

## 기술 스택

| 구분 | 기술 |
| --- | --- |
| **Language / UI** | Kotlin, Jetpack Compose, Material Design 3, Navigation Compose |
| **Architecture** | MVVM (`ViewModel`, `StateFlow`), Repository Pattern (`LifelogStore`) |
| **Local Storage** | Room Database (`LifelogDatabase`), DataStore Preferences |
| **AI Engine** | Firebase AI Logic (`Firebase.ai` · `gemini-3.8-flash`), Firebase App Check |
| **Cloud & Auth (선택)** | Firebase Authentication, Jetpack Credential Manager (Google Sign-In), Cloud Firestore |
| **Build System** | Gradle Kotlin DSL (`compileSdk 36`, `targetSdk 36`, `minSdk 24`, Java 11) |

---

## 프로젝트 구조

```text
.
├── app/
│   ├── build.gradle.kts
│   └── src/main/java/com/example/
│       ├── MainActivity.kt                  # App Check 초기화 및 Edge-to-Edge 진입점
│       ├── core/                            # App Check, 화면 모드 설정(DataStore)
│       ├── data/
│       │   ├── local/                       # Room Entity, DAO, Database, LocalLifelogRepository
│       │   ├── model/                       # BlogPost, WeeklyReport, AgentMessage, EditorialConfig 등
│       │   └── repository/                  # LifelogStore, BlogRepository(Firestore), AiBlogAgentRepository
│       └── ui/
│           ├── LifelogApp.kt                # 비로그인/로그인 라우팅 및 적응형 셸
│           ├── auth/                        # Google Sign-In (Credential Manager)
│           ├── components/                  # 매거진 카드, AI 배지, 태그 플로우 등 공용 UI
│           ├── screens/                     # Feed, Editor, Detail, AgentChat, Reports, PcWorkspace, Guide, Admin
│           ├── theme/                       # Material 3 라이프 매거진 컬러·타이포그래피·셰이프
│           └── viewmodel/                   # BlogViewModel, AgentViewModel
├── gradle/libs.versions.toml                # 의존성 버전 카탈로그
├── firebase.json                            # Firebase 프로젝트 설정
├── firebase-blueprint.json                  # Firestore 데이터 모델 및 보안 설계 청사진
├── firestore.rules                          # 사용자별 제로 트러스트 Firestore 보안 규칙
└── metadata.json                            # 앱 메타데이터
```

---

## 빌드 및 실행 방법

1. **사전 준비**
   - Android Studio (최신 Stable 이상) 및 JDK 11+ 환경이 필요합니다.
   - Firebase AI Logic 및 선택적 Google 클라우드 동기화를 사용하려면 Firebase 프로젝트에 연결된 `app/google-services.json`이 필요합니다.
2. **Gradle 빌드**
   ```bash
   gradle :app:assembleDebug
   ```
3. **로컬 단위 테스트 실행**
   ```bash
   gradle :app:testDebugUnitTest
   ```
4. **Firestore 보안 규칙 배포** (클라우드 동기화 사용 시)
   ```bash
   firebase deploy --only firestore:rules
   ```

---

## 데이터 저장 및 보안 정책

- **비로그인 상태**: Firestore 네트워크 호출 없이 온디바이스 Room 데이터베이스(`lifelog_local.db`)에만 데이터를 저장합니다.
- **Google 계정 연결 상태**: `firestore.rules`를 통해 인증된 사용자의 본인 데이터(`users/{userId}/...`)만 읽고 쓸 수 있도록 제한하며, 에디토리얼 전역 설정(`appConfig/editorial`)은 검증된 관리자만 수정할 수 있습니다.
