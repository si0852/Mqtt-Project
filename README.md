# 1. 셀프 필터링 가드가 포함된 코드를 빌드
./gradlew clean bootJar

# 2. 인프라 정화 후 업
docker compose down --volumes --remove-orphans
docker compose up --build
