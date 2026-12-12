pipeline {
  agent {
    docker {
      image 'mcr.microsoft.com/playwright:v1.65.2-noble'
      args '-u root'
    }
  }

  options {
    disableConcurrentBuilds(abortPrevious: true)
  }

  stages {
    stage('Setup Toolchain') {
      steps {
        sh '''
          set -e
          if ! command -v java >/dev/null 2>&1; then
            apt-get update -qq && apt-get install -y -qq openjdk-21-jdk-headless >/dev/null
          fi
          if ! command -v pnpm >/dev/null 2>&1; then
            npm install -g pnpm@11.25.0
          fi
          node -v
          pnpm -v
          java -version
        '''
      }
    }

    stage('Install Dependencies') {
      steps {
        sh 'pnpm install --frozen-lockfile'
        sh 'pnpm --filter @fleetpulse/e2e exec playwright install chromium'
      }
    }

    stage('Build, Lint, Typecheck & Test') {
      steps {
        sh 'pnpm turbo run build lint check-types test --env-mode=loose --concurrency=2'
      }
    }
  }

  post {
    always {
      archiveArtifacts artifacts: 'apps/e2e/playwright-report/**, apps/backend/**/build/reports/**', allowEmptyArchive: true
    }
  }
}
