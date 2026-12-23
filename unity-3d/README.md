# Neon Streets 3D

المرحلة الأولى (Neon Market) بعيسى أو آدم، بكاميرا جانبية مائلة تتبع اللاعب. الخطة
كاملة في `specs/002-3d-stage-one/PLAN_AR.md`. هذه نسخة المرحلة 1 من الخطة: لعب كامل
بمجسمات بسيطة مؤقتة، لا شكلًا نهائيًا.

## التشغيل على Mac

يلزم Unity `6000.3.22f1`. افتح مجلد `unity-3d` من Unity Hub ثم اضغط Play. أول فتح
ينزّل حزم Unity. المشهد `Stage1` شبه فارغ عمدًا: `NeonGame` يبني كل شيء عند التشغيل.

بناء أندرويد (الناتج في `unity-3d/Builds/Android`):

```bash
/Applications/Unity/Hub/Editor/6000.3.22f1/Unity.app/Contents/MacOS/Unity -batchmode -quit -buildTarget Android -projectPath "$PWD/unity-3d" -executeMethod NeonStreets.EditorTools.Build.Android -logFile "$PWD/unity-3d-android.log"
```

بناء آيفون (مشروع Xcode في `unity-3d/Builds/iPhone`). يلزم iOS Build Support من
Unity Hub، وXcode، وفريق توقيع يُختار داخل Xcode أو يُمرر في `NEON_APPLE_TEAM`:

```bash
/Applications/Unity/Hub/Editor/6000.3.22f1/Unity.app/Contents/MacOS/Unity -batchmode -quit -buildTarget iOS -projectPath "$PWD/unity-3d" -executeMethod NeonStreets.EditorTools.Build.IPhone -logFile "$PWD/unity-3d-iphone.log"
```

## التحكم

| الفعل | يد التحكم | لوحة المفاتيح |
|---|---|---|
| حركة | العصا أو الأسهم | WASD أو الأسهم |
| لكمة / ركلة | X / Y | J / K |
| قفز / اندفاع | A / B | Space / L |
| دفاع (مع الاستمرار، ويلتقط الأدوات) | L1 | U |
| كومبو قصير | L2 | O |
| طاقة / رابط العائلة | R1 / R2 | I / H |
| إيقاف مؤقت | Start | Esc |

اللمس بنفس توزيع أزرار Neon 2.7.0. وصل يد ثانية قبل START يُدخل البطل الآخر.

## البنية

- `Assets/NeonStreets/Core`: القتال والسوق منقولان من Java بلا أي اعتماد على Unity،
  بنبضة ثابتة 60 في الثانية. أسماء Java وترتيبها محفوظة لتسهيل المقارنة. فرق مقصود
  واحد: ضيف الرابط في اللعب الفردي هو دائمًا الآخر من عيسى وآدم (`pairOnly`).
- `Assets/NeonStreets/Game`: العرض والتحكم والصوت. يقرأ من النواة ولا يغيّر قواعدها.
  `CameraRig` الكاميرا، `Moves` الوضعيات، `Body` المجسمات المؤقتة، `Devices` الملف
  الوحيد الذي يتعامل مع أجهزة الإدخال الحقيقية.
- الموسيقى هي ملفات Neon نفسها محولة إلى OGG حتى تتكرر بلا فراغ.

## الفحوص (بلا Unity)

```bash
unity-3d/Tests/Parity/run.sh
```

يشغّل النواة على Java وC# بالمدخلات نفسها ويقارن كل الحقول في كل نبضة. يلزم JDK 11+
و.NET 8.

```bash
unity-3d/Tests/Preview/run.sh check
```

يلعب المرحلة كاملة عبر حلقة اللعبة الحقيقية بلاعب آلي، على مستويات وشاشات مختلفة،
ويفحص اللمس وبقاء اللاعب داخل الصورة. `run.sh shots <مجلد>` يرسم صورًا منها. هذا
العارض بديل للمعاينة: يستخدم three.js لا Unity، فلا يثبت شكل الإضاءة أو الأداء.
