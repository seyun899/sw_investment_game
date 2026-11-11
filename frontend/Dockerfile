FROM node:26.13.0

WORKDIR /app

# npm 버전 통일
RUN npm install -g npm@11.20.0

# 의존성 설치
COPY package.json
package-lock.json ./
RUN npm ci

# 프로젝트 파일 복사
COPY . .

EXPOSE 5173

CMD ["npm", "run", "dev", "--", "--host", "0.0.0.0", "--port", "5173"]