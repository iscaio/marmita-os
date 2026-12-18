---
name: nova-feature-angular
description: Padrão para criar features no futuro frontend Angular do MarmitaOS (pasta app/): componentes standalone com Signals, Reactive Forms espelhando validações da API, CSS puro retrô-utilitário, services em core/ com interceptor Bearer e tratamento de erros via ErroResponse.
---

# Nova feature Angular — MarmitaOS (`app/`)

Use este roteiro ao criar features na futura fase `app/` (Angular) do MarmitaOS. O frontend consome a API Spring em `http://localhost:8080` (CORS liberado para `http://localhost:4200`) e segue o contrato de erros `ErroResponse` do backend.

## 1. Componentes, estado e formulários

- **Componentes Standalone:** usar `@Component({ standalone: true, imports: [...] })` (ou `standalone: true` explícito, conforme versão do Angular). Não criar `NgModule` para novas features.
- **Signals para estado local:**
  - Usar `signal`, `computed` e `effect` para estado de tela (lista, carregando, erro, filtros).
  - Preferir `input()`/`output()` baseados em signals em componentes filhos; se usar Observable (ex.: HTTP), converter com `toSignal` ou atualizar signals em `subscribe`.
  - Evitar estado duplicado/derivado desnecessário e `BehaviorSubject` para estado simples de tela.
- **Reactive Forms:**
  - Usar `FormBuilder`/`FormGroup`/`FormControl` (ou typed forms) — nunca template-driven `ngModel` para novos formulários.
  - Espelhar **exatamente** os limites dos DTOs `*Request` da API em `api/src/main/java/br/com/marmitaos/dto/`:
    - `Validators.required`/`requiredTrue` ⇔ `@NotBlank`/`@NotNull`.
    - `Validators.maxLength`, `minLength`, `min`, `max`, `pattern` ⇔ `@Size`, `@Min`, `@Max`, `@Digits`, `@PositiveOrZero`.
    - Mensagens de erro em português, exibidas junto ao campo quando `touched`/`dirty` e inválido.
  - Validar no formulário antes de enviar, mas manter a validação do servidor (o backend é a fonte da verdade e pode retornar `400`).
  - O payload enviado deve conter apenas os campos do DTO de request (nenhum campo extra como `usuarioId`).

## 2. Estilo visual (CSS puro)

- Usar **apenas CSS puro** (`.css`/`.scss` simples), sem bibliotecas pesadas de UI (sem Angular Material, Bootstrap, Tailwind etc.) salvo necessidade explícita aprovada.
- Definir e reutilizar variáveis `:root` do tema retrô-utilitário:
  - Fundo/bege: `#F6F2E9`
  - Verde: `#3E6B52`
  - Laranja/terracota: `#D4652F`
  - Criar também variáveis derivadas para texto, bordas, superfícies e estados (hover/foco/erro) mantendo a paleta e bom contraste.
- Centralizar tokens de tema em um CSS global (`src/styles.css`) e usar `var(--...)` nos componentes; evitar cores hardcoded repetidas.
- Manter estética retrô-utilitário: bordas visíveis, tipografia legível, foco acessível, layout responsivo e estados de loading/erro/vazio claros.

## 3. Acesso à API exclusivamente via `core/`

- Componentes **não** usam `HttpClient` diretamente: toda chamada HTTP fica em services em `src/app/core/` (ex.: `core/marmitas/marmita.service.ts`, `core/auth/auth.service.ts`).
- Services devem:
  - Tipar requests/responses com interfaces/models alinhados aos DTOs do backend (`MarmitaRequest`, `MarmitaResponse`, `ErroResponse`, `AuthResponse`, etc.).
  - Montar URLs a partir da base da API em `environment.ts` (ex.: `apiUrl: 'http://localhost:8080'`), sem strings espalhadas.
  - Armazenar o token JWT (ex.: `localStorage`) via serviço de autenticação dedicado e expor estado de sessão com signals.
- **HTTP Interceptor funcional** (`core/interceptors/auth.interceptor.ts`, registrado em `app.config.ts` com `provideHttpClient(withInterceptors([...]))`):
  - Anexar `Authorization: Bearer <token>` em todas as requisições destinadas à API quando houver token.
  - Em resposta `401`, limpar o token/sessão e redirecionar para a rota de login.
  - **Sem loop:** não redirecionar novamente se a requisição já for para `/api/auth/**` (login/register) ou se o usuário já estiver na rota de login; evitar interceptar a própria navegação repetidamente (ex.: usar guarda/flag ou checar `router.url`).
  - Não anexar token em requisições para domínios externos.

## 4. Feedback visual de erros

- Tratar respostas de erro do backend no formato `ErroResponse`:

```json
{ "status": 400, "erro": "...", "mensagem": "...", "detalhes": ["campo: msg"], "timestamp": "..." }
```

- Exibir ao usuário a `mensagem` (e `detalhes` de validação quando `400`) em português, em local visível (alerta/banner ou mensagem de campo), sem nunca mostrar stacktrace, corpo bruto da resposta ou detalhes técnicos.
- Comportamento por status:
  - `400` — exibir `mensagem` e `detalhes`, associando erros de campo ao formulário quando possível.
  - `401` — tratar no interceptor (limpar sessão e ir para login); na tela de login exibir "E-mail ou senha inválidos".
  - `404` — mensagem amigável de recurso não encontrado (ex.: "Registro não encontrado").
  - `422` — exibir `mensagem` de regra de negócio (ex.: "Não é possível decrementar: estoque já está zerado").
  - `409` — exibir `mensagem` de conflito.
  - `500` — mensagem genérica (ex.: "Ocorreu um erro inesperado. Tente novamente.") e nunca o corpo técnico.
  - Falha de rede/offline — mensagem genérica de conexão.
- Centralizar o parsing de `HttpErrorResponse` em um helper/service em `core/` para padronizar a extração de `mensagem`/`detalhes` com fallback seguro.
- Sempre encerrar estados de loading (`finally`) e permitir nova tentativa.

## Checklist rápido

- [ ] Componente Standalone.
- [ ] Signals para estado local.
- [ ] Reactive Forms com validadores espelhando os limites dos DTOs da API.
- [ ] CSS puro com variáveis `:root` (`#F6F2E9`, `#3E6B52`, `#D4652F`), sem libs pesadas de UI.
- [ ] HTTP somente via services em `core/`.
- [ ] Interceptor anexa `Authorization: Bearer <token>` e trata `401` sem loop.
- [ ] Feedback claro para `400`/`422`/`404`/`500` usando `ErroResponse`, sem detalhes técnicos.
