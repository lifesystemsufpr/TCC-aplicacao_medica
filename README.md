# TCC - Aplicação Médica

Projeto de TCC para o desenvolvimento de um sistema web e mobile voltado ao acompanhamento de pacientes em investigação ou tratamento do câncer do colo do útero, com gerenciamento de informações e visualização de indicadores.

## Estrutura do projeto

* **frontend-mobile** — Aplicação mobile.
* **frontend-web** — Aplicação web.
* **backend** — API e serviços do sistema.

## Como rodar o projeto

### Aplicação web, API e banco de dados

Instale o Git e o Docker com Docker Compose. No Windows, abra o Docker Desktop antes de começar. Para obter o projeto, execute:

```bash
git clone https://github.com/lifesystemsufpr/TCC-aplicacao_medica.git
cd TCC-aplicacao_medica
```

Na raiz do projeto, copie `.env.example` para `.env`. No Prompt de Comando do Windows, use `copy .env.example .env`. No Linux ou macOS, use `cp .env.example .env`.

Abra o arquivo `.env` e preencha os quatro campos: `MYSQL_USER` (usuário da aplicação, por exemplo, `colpocare_app`), `MYSQL_PASSWORD` (senha desse usuário), `MYSQL_ROOT_PASSWORD` (senha do administrador do MySQL) e `JWT_SECRET` (chave secreta aleatória para assinar os tokens). Mantenha esses valores apenas no seu ambiente.

Na mesma pasta, suba os serviços e confira o estado dos contêineres:

```bash
docker compose --profile full up -d --build
docker compose --profile full ps
```

Na primeira execução, aguarde a inicialização do MySQL e da API. Abra [http://localhost:8080](http://localhost:8080) para acessar a aplicação web. A API usa a porta `8081`, e o MySQL fica disponível localmente na porta `3307`. Em um banco novo, o backend cria o administrador inicial com as credenciais definidas em [DataSeeder.java](backend/src/main/java/br/com/colpocare/core/config/DataSeeder.java).

Para acompanhar a inicialização da API, use `docker compose logs -f backend`. Para encerrar os serviços preservando o banco, execute `docker compose --profile full down`.

### Aplicativo mobile no emulador Android

Com os serviços acima em execução, abra um emulador pelo Android Studio. Em outro terminal, com Node.js e npm instalados, execute a partir da raiz do projeto:

```bash
cd frontend-mobile
npm install
npm run android
```

O Expo inicia na porta `8082`. Use uma versão do Expo Go compatível com o SDK 57 do projeto. No emulador Android, o aplicativo acessa a API do computador em `http://10.0.2.2:8081` por padrão.

## Como gerar as builds

### Web (Angular)

Na pasta `frontend-web`, execute `npm ci`. Escolha a configuração conforme o uso:

| Uso | Comando | API usada pelo navegador |
| --- | --- | --- |
| Desenvolvimento, com mapas de código-fonte | `npm run build -- --configuration=development` | `http://localhost:8081/api` |
| Produção, com otimizações | `npm run build -- --configuration=production` | `http://localhost:8081/api` |
| Produção servida pelo Nginx do projeto | `npm run build -- --configuration=production,docker` | `/api` no mesmo endereço da aplicação |

Os arquivos para servir ficam em `frontend-web/dist/frontend-web/browser/`. Para publicar com o Nginx do projeto, o Dockerfile já executa a terceira opção. A partir da raiz, `docker compose --profile full build frontend` gera a imagem da web. O perfil `full` seleciona serviços do Compose. As configurações de compilação do Angular ficam em [angular.json](frontend-web/angular.json).

### Mobile (Android)

O desenvolvimento local usa o Expo Go, conforme a seção do emulador acima. Para compilar uma versão nativa de depuração localmente, com Android SDK e JDK configurados e um emulador aberto, execute `npx expo run:android --port 8082` na pasta `frontend-mobile`.

Para gerar um arquivo de distribuição na nuvem, o projeto define dois perfis em [eas.json](frontend-mobile/eas.json). Na pasta `frontend-mobile`, instale as dependências com `npm install`, entre na conta Expo da equipe com `npx eas-cli@latest login` e vincule o projeto EAS da equipe com `npx eas-cli@latest init` caso seja o primeiro uso nesse clone.

Antes de compilar, configure `EXPO_PUBLIC_API_URL` no ambiente EAS correspondente (`preview` ou `production`). Use a URL HTTPS do servidor acessível pelo aparelho, sem o sufixo `/api`, pois o aplicativo já o inclui nas chamadas. [Configuração de variáveis no Expo](https://docs.expo.dev/eas/environment-variables/manage/)

| Uso | Comando em `frontend-mobile` | Arquivo gerado |
| --- | --- | --- |
| Teste em aparelho ou demonstração | `npx eas-cli@latest build --platform android --profile preview` | APK instalável |
| Distribuição pela Google Play | `npx eas-cli@latest build --platform android --profile production` | Android App Bundle (AAB) |

Ao concluir, o EAS fornece o link para baixar o arquivo. Para atualizar uma aplicação já distribuída, use o projeto EAS e as credenciais de assinatura correspondentes.

## Fluxo de Contribuição para a Main

> Nosso repositório é protegido, então **não é permitido fazer push diretamente na `main`**.  
> Todas as alterações devem passar por uma branch secundária e depois ser integradas via **Pull Request** no **GitHub**.

### Passo a Passo 📝

#### 💡 Dica Importante

Sempre atualize sua branch com a **`main`** antes de abrir o **PR**:

```bash
git checkout nome-da-sua-branch
git pull origin main
```

---

1. **Crie uma branch para sua funcionalidade ou correção:**
   ```bash
   git checkout -b nome-da-sua-branch
   ```

2. **Commite suas alterações;**
3. **Envie sua branch para o repositório remoto:**
   ```bash
   git push origin nome-da-sua-branch
   ```

4. **Abra um Pull Request no GitHub da `sua-branch` para a `main`;**
5. **Confirme o Merge da Pull Request.**
