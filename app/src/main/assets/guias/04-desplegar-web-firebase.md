---
topic: Web y Firebase
title: "Desplegar una web con Firebase Hosting (guía extensa)"
summary: Guía completa para publicar una web (estática o SPA como React/Vite) en Firebase Hosting: proyecto, configuración, build, dominios personalizados, cabeceras, CI/CD con GitHub Actions, entornos, rollback y resolución de problemas.
tags: firebase, hosting, web, deploy, vite, github-actions, dns, spa
order: 4
---

Firebase Hosting sirve sitios estáticos y aplicaciones de una sola página (SPA) de forma rápida y gratuita en su plan Spark, con HTTPS automático y CDN global. Esta guía cubre el flujo completo: desde crear el proyecto hasta automatizar los despliegues con GitHub Actions y resolver los fallos más habituales.

## 1. Cuándo usar Firebase Hosting

- **Webs estáticas** (HTML, CSS, JS) o generadas con un framework: Astro, Hugo, Eleventy, Next.js en exportación estática, etc.
- **SPA** con React, Vue, Angular, Svelte o Vite: el enrutado lo hace el cliente y el servidor debe devolver `index.html` en cualquier ruta.
- **Prototipos y portfolios** con dominio propio y certificado SSL gratuito.
- Si necesitas **SSR dinámico** (Next.js con servidor, Nuxt, etc.), valora Firebase App Hosting o Cloud Run; Hosting clásico solo sirve archivos estáticos (más funciones de rewrite a Cloud Functions).

Ventajas prácticas: despliegue con un comando, rollback en un clic, vistas previas por canal (*Hosting Channels*), integración con Firestore/Auth/Storage del mismo proyecto y dominio `.web.app` / `.firebaseapp.com` incluido.

## 2. Requisitos previos

| Herramienta / cuenta | Detalle |
|---|---|
| Cuenta de Google | La que será propietaria del proyecto de Firebase |
| Node.js | 18 o superior (20 LTS recomendado). Comprueba con `node -v` |
| npm o pnpm | `npm -v` |
| Firebase CLI | `npm install -g firebase-tools` |
| Git | Recomendado para versionar y automatizar despliegues |

Comprueba la instalación y autentica:

```bash
firebase --version
firebase login
firebase projects:list
```

Si trabajas en un servidor sin navegador, usa `firebase login:ci` o una cuenta de servicio para generar un token.

## 3. Crear el proyecto en Firebase Console

1. Entra en <https://console.firebase.google.com> y pulsa **Agregar proyecto**.
2. Elige un nombre (por ejemplo `mi-portfolio`) y acepta el ID que propone o personalízalo.
3. Google Analytics es opcional; puedes desactivarlo si no lo vas a usar.
4. Con el proyecto creado, ve al menú lateral **Compilación → Hosting** y pulsa **Comenzar**.
5. La consola te guiará para instalar la CLI, pero puedes saltarte los pasos y hacerlo desde terminal para tener el control.

> El plan **Spark** (gratuito) es suficiente para la mayoría de webs personales. El plan **Blaze** (pago por uso) hace falta si usas Cloud Functions, App Hosting, o si necesitas límites más altos. Activa una **alerta de presupuesto** en Google Cloud si pasas a Blaze.

## 4. Vincular el proyecto local

Desde la raíz de tu web (donde está `package.json` o `index.html`):

```bash
firebase use --add
```

La CLI mostrará tus proyectos; elige el correcto y asigna un alias, por ejemplo `production` o `default`. Esto crea el archivo `.firebaserc`:

```json
{
  "projects": {
    "default": "mi-portfolio"
  }
}
```

También puedes ejecutar `firebase init hosting` para generar `firebase.json` y la carpeta pública. Responderá a preguntas como:

- **Public directory**: `dist` (Vite/React), `build` (Create React App), `out` (Next.js export), `public` (HTML plano)...
- **Single-page app**: sí si usas React Router, Vue Router, etc.
- **Configurar builds automáticos con GitHub Actions**: se puede dejar para después (ver sección 11).
- **Sobrescribir index.html**: no, si ya tienes el tuyo.

## 5. Configurar `firebase.json`

El archivo `firebase.json` controla qué se sube y cómo se sirve. Un ejemplo recomendado para una SPA con Vite:

```json
{
  "hosting": {
    "public": "dist",
    "ignore": [
      "firebase.json",
      "**/.*",
      "**/node_modules/**"
    ],
    "rewrites": [
      {
        "source": "**",
        "destination": "/index.html"
      }
    ],
    "headers": [
      {
        "source": "/assets/**",
        "headers": [
          {
            "key": "Cache-Control",
            "value": "public, max-age=31536000, immutable"
          }
        ]
      },
      {
        "source": "**/*.@(js|css|png|jpg|jpeg|gif|svg|webp|ico|woff2)",
        "headers": [
          {
            "key": "Cache-Control",
            "value": "public, max-age=604800"
          }
        ]
      },
      {
        "source": "/index.html",
        "headers": [
          {
            "key": "Cache-Control",
            "value": "no-cache, no-store, must-revalidate"
          }
        ]
      },
      {
        "source": "**",
        "headers": [
          {
            "key": "X-Content-Type-Options",
            "value": "nosniff"
          },
          {
            "key": "Referrer-Policy",
            "value": "strict-origin-when-cross-origin"
          },
          {
            "key": "Permissions-Policy",
            "value": "camera=(), microphone=(), geolocation=()"
          }
        ]
      }
    ]
  }
}
```

Puntos clave:

- **`public`** debe ser la carpeta que genera tu comando de build (Vite usa `dist`).
- **`rewrites`** con `"source": "**"` y `"destination": "/index.html"` evita los 404 al recargar rutas de una SPA. Si tu app usa rutas reales o hay un `404.html`, ajusta las reglas.
- **`headers`**: `index.html` no cacheado para que los usuarios vean la nueva versión tras un deploy; los archivos con hash de Vite (carpeta `assets/`) pueden cachearse para siempre.
- **`cleanUrls`** (`true`) y **`trailingSlash`** son opcionales; no los mezcles con rewrites si usas rutas de SPA.
- Para una web con múltiples sitios (por ejemplo portfolio y blog en el mismo proyecto), usa `hosting: [{ "target": "portfolio", ... }, { "target": "blog", ... }]`.

## 6. Variables de entorno en el build

Casi todas las webs modernas leen variables de entorno al compilar (Vite usa el prefijo `VITE_`, Next.js `NEXT_PUBLIC_`). Ten en cuenta:

- Las variables `VITE_*` **se incrustan en el JavaScript público**. Nunca pongas ahí contraseñas, tokens privados ni claves de cuenta de servicio.
- Las claves públicas de Firebase (`apiKey`, `authDomain`, `projectId`...) sí van al cliente; la seguridad real la dan las **reglas de Firestore/Storage** y **Firebase Auth**.
- Guarda tus variables locales en `.env.local` y en `.gitignore`.
- En CI/CD añade las variables como *secrets* del repositorio y pásalas al paso de build.
- Para secretos de servidor usa Cloud Functions con Secret Manager o `firebase functions:secrets:set`.

Ejemplo de `.env.local`:

```bash
VITE_FIREBASE_API_KEY=AIzaSy...
VITE_FIREBASE_AUTH_DOMAIN=mi-portfolio.firebaseapp.com
VITE_FIREBASE_PROJECT_ID=mi-portfolio
VITE_FIREBASE_STORAGE_BUCKET=mi-portfolio.firebasestorage.app
VITE_FIREBASE_MESSAGING_SENDER_ID=123456789
VITE_FIREBASE_APP_ID=1:123456789:web:abc123
```

## 7. Compilar y probar en local

1. Instala dependencias y compila la versión de producción:

   ```bash
   npm install
   npm run build
   ```

2. Comprueba que la carpeta de salida existe y contiene `index.html`.
3. Sirve el resultado con el emulador de Hosting **antes** de desplegar:

   ```bash
   firebase emulators:start --only hosting
   ```

   Se abrirá en `http://127.0.0.1:5000` (o el puerto que indique). Prueba rutas profundas, recargas con F5 y recursos estáticos.
4. Alternativa rápida sin emulador:

   ```bash
   firebase serve --only hosting
   ```

> Si el puerto 5000 está ocupado, usa `firebase emulators:start --only hosting --port 5005 --ui-port 4005`.

## 8. Primer despliegue

```bash
firebase deploy --only hosting
```

Al terminar, la CLI muestra las URLs de publicación:

- `https://mi-portfolio.web.app`
- `https://mi-portfolio.firebaseapp.com`

Opciones útiles del comando:

```bash
# Elegir proyecto y mensaje de versión
firebase deploy --only hosting --project mi-portfolio --message "Primera versión"

# Desplegar solo un sitio concreto de un firebase.json múltiple
firebase deploy --only hosting:portfolio

# Desplegar todo (reglas de Firestore, funciones, hosting...)
firebase deploy
```

Para que las reglas de Firestore/Storage viajen en el mismo despliegue, define los archivos en `firebase.json` y usa:

```bash
firebase deploy --only firestore:rules,firestore:indexes,storage,hosting
```

## 9. Dominio personalizado y HTTPS

1. En Firebase Console ve a **Hosting → Añadir dominio personalizado**.
2. Escribe tu dominio (por ejemplo `maurod.es`) o subdominio (`www.maurod.es`).
3. Firebase indicará los **registros DNS** que debes crear en tu proveedor (Cloudflare, Namecheap, IONOS, Donweb...):
   - Un registro **TXT** de verificación (`firebase=mi-proyecto`).
   - Registros **A** para el dominio raíz: `151.101.1.195` y `151.101.65.195`.
   - Un registro **CNAME** para `www` apuntando a `mi-proyecto.web.app`.
4. Crea los registros y espera la propagación (de minutos a 24-48 horas). Luego vuelve a la consola y pulsa **Verificar**.
5. Firebase emite el certificado TLS automáticamente; suele tardar entre minutos y unas horas. Firefox puede tardar más si el dominio es nuevo.
6. Si usas Cloudflare con proxy naranja, pon los registros en **solo DNS (gris)** para evitar bloqueos de verificación; luego puedes decidir si activar proxy.

Comprueba DNS desde terminal:

```bash
nslookup mi-portfolio.web.app
nslookup www.midominio.com
```

## 10. Rollback y releases

Cada deploy crea una versión inmutable. Si algo sale mal:

- **Consola:** Hosting → *Historial de versiones* → botón **Revertir** de una versión anterior.
- **CLI:**

  ```bash
  firebase hosting:releases:list
  firebase hosting:rollback
  ```

- Para desplegar solo un archivo concreto en pruebas, existen carpetas de versión anteriores en la consola. Lo habitual es corregir y volver a desplegar.

## 11. Despliegue automático con GitHub Actions

La forma más cómoda es conectar el repo de GitHub a Hosting. La CLI lo configura casi todo:

```bash
firebase init hosting:github
```

Te guiará para:

- Autorizar el repositorio y las ramas.
- Crear una **cuenta de servicio** con los permisos necesarios y guardar su clave como *secret* de GitHub (`FIREBASE_SERVICE_ACCOUNT_MI_PROYECTO`).
- Generar un workflow en `.github/workflows/` que despliega a producción en push a `main` y crea vistas previas en pull requests.

Un workflow típico (Vite + Node 20):

```yaml
name: Deploy to Firebase Hosting on merge

on:
  push:
    branches:
      - main
  pull_request:

permissions:
  checks: write
  contents: read
  pull-requests: write

jobs:
  build_and_deploy:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-node@v4
        with:
          node-version: 20
          cache: npm
      - run: npm ci
      - run: npm run build
        env:
          VITE_FIREBASE_API_KEY: ${{ secrets.VITE_FIREBASE_API_KEY }}
          VITE_FIREBASE_AUTH_DOMAIN: ${{ secrets.VITE_FIREBASE_AUTH_DOMAIN }}
          VITE_FIREBASE_PROJECT_ID: ${{ secrets.VITE_FIREBASE_PROJECT_ID }}
          VITE_FIREBASE_STORAGE_BUCKET: ${{ secrets.VITE_FIREBASE_STORAGE_BUCKET }}
          VITE_FIREBASE_APP_ID: ${{ secrets.VITE_FIREBASE_APP_ID }}
      - uses: FirebaseExtended/action-hosting-deploy@v0
        with:
          repoToken: ${{ secrets.GITHUB_TOKEN }}
          firebaseServiceAccount: ${{ secrets.FIREBASE_SERVICE_ACCOUNT }}
          channelId: live
          projectId: mi-portfolio
```

- En pull requests, cambia `channelId: live` por una vista previa (generalmente la acción lo gestiona con `channelId: ${{ github.head_ref }}` o deja que `firebase init hosting:github` genere ambos workflows).
- Si usas `pnpm` o `yarn`, ajusta los pasos de instalación (`corepack enable`, `pnpm install --frozen-lockfile`).
- Revisa que `.env.local` **no** se suba al repo; el workflow debe recibir las variables desde los secrets.

## 12. Entornos de staging y producción

Puedes tener dos proyectos de Firebase (`mi-portfolio-dev` y `mi-portfolio`) y alternar con alias en `.firebaserc`:

```json
{
  "projects": {
    "staging": "mi-portfolio-dev",
    "production": "mi-portfolio"
  }
}
```

Uso:

```bash
firebase use staging && firebase deploy --only hosting
firebase use production && firebase deploy --only hosting
```

Para pruebas sin tocar producción también sirven los **canales de vista previa**:

```bash
firebase hosting:channel:deploy feature-nueva --expires 7d
```

Cada canal devuelve una URL temporal con su propia versión, ideal para enseñar cambios o probar en móvil.

## 13. Seguridad y buenas prácticas

- **No subas `.env.local`, claves privadas ni cuentas de servicio** al repositorio.
- La `apiKey` de Firebase es pública por diseño; protege los datos con reglas estrictas de Firestore, Storage y Auth.
- Activa **Firebase App Check** si tu web usa servicios de Firebase sensibles.
- Añade cabeceras de seguridad (`X-Content-Type-Options`, `Referrer-Policy`, `Permissions-Policy`; valora `Content-Security-Policy` si tu web no usa scripts inline).
- Configura reglas de `firestore.rules` y `storage.rules` en el repo y despliégalas junto con Hosting.
- Usa la **cuenta de servicio solo con rol de Hosting Admin** para CI/CD, no una cuenta personal con permisos totales.
- En proyectos con Cloud Functions, limita las claves y usa Secret Manager para tokens.
- Mantén las dependencias actualizadas y revisa los *Dependabot alerts* de GitHub.

## 14. Integración con Firestore, Auth y Storage

El flujo habitual de una web con login:

1. Crea la app web en *Configuración del proyecto → Tus apps* y copia la configuración a `.env.local`.
2. Activa los proveedores de **Authentication** que necesites (correo/contraseña, Google, GitHub...).
3. Añade el dominio de Hosting (`mi-portfolio.web.app` y el dominio propio) en *Authentication → Settings → Authorized domains*.
4. Define las reglas de Firestore/Storage según roles (por ejemplo, solo miembros aprobados leen una colección) y pruébalas con el emulador:

   ```bash
   firebase emulators:start --only auth,firestore,hosting
   ```

5. Despliega reglas:

   ```bash
   firebase deploy --only firestore:rules,firestore:indexes,storage
   ```

6. Si usas custom claims para roles, adminístralos con la Admin SDK mediante un script (por ejemplo `scripts/set-admin.ts`) usando una cuenta de servicio en local y nunca desde el cliente.

## 15. Problemas frecuentes

| Síntoma | Causa probable | Solución |
|---|---|---|
| 404 al recargar una ruta de React Router | Falta el rewrite de SPA | Añade `"rewrites": [{ "source": "**", "destination": "/index.html" }]` y vuelve a desplegar |
| Página en blanco tras el deploy | Rutas absolutas, `base` mal configurado o variables vacías | Revisa `base` en Vite, la consola del navegador y que el build recibió las variables `VITE_*` |
| Los cambios no aparecen | Caché de `index.html` o build antiguo | Comprueba `Cache-Control: no-cache` para `index.html`, borra `dist`, usa `npm ci` y reconstruye |
| `Site not found` al abrir la URL | Proyecto incorrecto o Hosting no inicializado en ese proyecto | Ejecuta `firebase use` correcto y `firebase init hosting`; mira la URL impresa por la CLI |
| `firebase: command not found` | CLI no instalada o `npm` global fuera del PATH | `npm install -g firebase-tools` y revisa `npm prefix -g` |
| Error de autenticación `HTTP 401` | Sesión caducada | `firebase login --reauth` |
| Dominio personalizado no verifica | Registros DNS erróneos o proxy activado | Revisa los registros exactos en Hosting → Dominio personalizado y desactiva proxy temporalmente |
| SSL pendiente durante horas | Propagación DNS o certificado en emisión | Espera hasta 24 h; verifica que los registros A/CNAME coinciden |
| `rewrites` no funciona con archivos reales | Regla demasiado amplia o sitio incorrecto | Coloca reglas más específicas antes y comprueba el sitio objetivo |
| Deploy muy lento | Se suben `node_modules` o archivos grandes | Añade `ignore` en `firebase.json` y comprueba el tamaño de `public` |
| Límite de cuota en Spark | Muchas transferencias o funciones | Evalúa el uso o pasa a Blaze con alerta de presupuesto |

## 16. Comandos de referencia rápida

```bash
# Autenticación y proyectos
firebase login
firebase logout
firebase projects:list
firebase use --add
firebase use production

# Desarrollo local
npm run build
firebase emulators:start --only hosting
firebase serve --only hosting

# Despliegue
firebase deploy --only hosting
firebase deploy --only hosting:portfolio --message "v1.2"
firebase deploy --only firestore:rules,storage,hosting
firebase hosting:channel:deploy preview --expires 3d

# Releases y rollback
firebase hosting:releases:list
firebase hosting:rollback

# Diagnóstico
firebase doctor
firebase --debug deploy --only hosting
```

## 17. Checklist antes de publicar

- [ ] `npm run build` termina sin errores y la carpeta de salida es la configurada en `firebase.json`
- [ ] `firebase emulators:start --only hosting` sirve la web y las rutas de SPA funcionan al recargar
- [ ] `.env.local` está en `.gitignore` y las variables públicas necesarias están en el build o en los secrets de CI
- [ ] `firebase.json` incluye rewrites, caché de `index.html` como `no-cache` y cabeceras de seguridad
- [ ] Reglas de Firestore/Storage probadas y desplegadas si la web usa Firebase
- [ ] Dominios de Hosting añadidos en Authentication → Authorized domains
- [ ] `firebase deploy --only hosting` publica y la URL `.web.app` carga sin errores en consola
- [ ] Dominio personalizado verificado con HTTPS activo
- [ ] Workflow de GitHub Actions con service account de permisos mínimos (si se automatiza)
- [ ] Protocolo de rollback conocido (`firebase hosting:rollback` o pestaña Versiones)

Con esto tienes un flujo completo para publicar y mantener una web en Firebase Hosting, con despliegues reproducibles, caché correcta, dominio propio y automatización segura.
