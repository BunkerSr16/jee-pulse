# JEE Pulse — The Exam Desk

A responsive, installable dashboard for public notices from JEE Main, JEE Advanced and JoSAA.

GitHub Pages publishing source: GitHub Actions.

## Publish

1. Make this repository public.
2. Open **Settings → Pages** and choose **GitHub Actions** as the publishing source.
3. Open **Actions → JEE Pulse - Refresh and deploy → Run workflow**.
4. The site will be available at https://YOUR-USERNAME.github.io/jee-pulse/.

The workflow refreshes the notice feed approximately every 15 minutes and deploys the website. GitHub may delay scheduled runs. The feed collector is best-effort HTML parsing, not an official API, and can miss notices when a portal changes. Always verify deadlines and details on the original official notice.

## Install

Open the published HTTPS site in a compatible browser. On Android Chrome or desktop Chrome/Edge, select **Install app** or **Add to Home screen**. New notices are fetched while the app is open; browser alerts require permission and are not guaranteed after the browser is fully closed.

JEE Pulse is an independent project, not an official NTA, IIT or JoSAA application.