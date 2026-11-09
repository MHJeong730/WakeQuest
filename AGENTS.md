# WakeQuest Agent Usage Rules

이 문서는 팀 프로젝트에서 AI 에이전트(Gemini in Android Studio)를 사용할 때 팀원 모두가 지켜야 할 공통 규칙을 정의합니다.

## 기본 규칙 (General Rules)
1. **허용된 도구:** 오직 Android Studio Agent Mode만 사용합니다. (Cursor, Copilot 등 타 에이전트 사용 금지)
2. **보안:** API 키, Keystore 비밀번호 등 시크릿 정보는 절대 커밋하지 않으며, `.aiexclude` 파일에 반드시 등록합니다.
3. **코드 리뷰:** 에이전트가 생성한 모든 코드는 맹목적으로 수락하지 않고, 반드시 동작 원리를 이해하고 리뷰한 뒤 적용(Accept)합니다. 최종 인터뷰에서 본인 파트 및 팀원의 코드 동작 원리를 설명할 수 있어야 합니다.

## 아키텍처 및 코딩 컨벤션 (Architecture & Conventions)
- **UI 구현:** 기획안에 명시된 대로 Geon Kim은 **XML Layouts**을 사용하여 UI를 구성합니다.
- **아키텍처 패턴:** MVVM 패턴을 지향하며, UI 상태는 ViewModel에서 관리합니다.
- **데이터베이스:** 로컬 데이터 저장은 Room Database를 사용합니다 (Jeong Minhee 담당).

## 에이전트 툴 관리
- 새로운 룰이나 스킬이 필요할 경우 `.agents/rules/` 또는 `.agents/skills/` 폴더에 추가하고, 이 파일(AGENTS.md)에 기록을 남긴 뒤 커밋하여 팀원과 공유합니다.
- MCP 설정은 개인이 로컬 환경에 구성하되, `docs/agent-tools/mcp.redacted.json` 파일을 통해 토큰이 제거된 설정 템플릿만 공유합니다.