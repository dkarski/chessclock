# Legal texts in About: translations and review

Strings: `privacy_data_title`, `privacy_data`, `about_legal`, `legal_notes` (with the other About texts) in
`app/src/main/res/values*/strings.xml`. English is the source; all 62 translation folders have every string.

## Wording
- `privacy_data`: "Your settings are stored only on this phone and are deleted when you uninstall the app. Nothing is
  collected, sent anywhere or shared with third parties."
- `legal_notes`: "%1$s is an independent app. It contains no third-party trademarks." (`%1$s` = app name)

They describe the starter's behavior: no INTERNET permission, no permissions, `allowBackup="false"`, and a
license list matching the dependencies (MMD, AndroidX/Compose, Kotlin, ZXing, Lato). An app that stores more
(for example a saved game) or needs its own legal note overrides these strings in its own `values*/strings.xml`.

## Status (2026-11-22/23)
- The titles reuse translations already reviewed in an app built on this starter; the two bodies were derived from
  reviewed translations by removing app-specific parts and adjusting grammar.
- `scripts/i18n_check.py`: 0 errors. Rendering checked on the Kompakt_K1 emulator in About (Privacy and Legal notes
  expanded) for fa, he, ur (RTL), zh-Hans, ja, ko, hi, ta, th, my, km, ka, ru, de, pl and en: no missing glyphs,
  no clipping; the app name is ordered correctly inside RTL sentences.
- **Known limitation: not reviewed by native speakers.** The two bodies (table below) are derived from reviewed app translations but were not checked as a whole by native speakers.

## Review table

| Lang | privacy_data_title | privacy_data | about_legal | legal_notes |
|---|---|---|---|---|
| b+fil | Ang iyong data | Ang iyong mga setting ay nakaimbak lang sa teleponong ito at nabubura kapag in-uninstall mo ang app. Walang kinokolekta, ipinapadala, o ibinabahagi sa iba. | Mga legal na paalala | Ang %1$s ay isang independiyenteng app. Wala itong trademark ng iba. |
| b+zh+Hans | 你的数据 | 设置仅保存在这部手机上，卸载应用时会一并删除。不会收集、发送或与第三方共享任何内容。 | 法律声明 | %1$s 是一款独立应用，不包含任何第三方商标。 |
| b+zh+Hant | 你的資料 | 設定只會儲存在這支手機上，解除安裝 App 時會一併刪除。不會收集、傳送或與第三方分享任何內容。 | 法律聲明 | %1$s 是一款獨立 App，不含任何第三方商標。 |
| be | Вашы даныя | Налады захоўваюцца толькі на гэтым тэлефоне і выдаляюцца разам з праграмай. Нічога не збіраецца, не адпраўляецца і не перадаецца трэцім асобам. | Прававая інфармацыя | %1$s — незалежная праграма. Яна не змяшчае гандлёвых марак трэціх асоб. |
| bg | Вашите данни | Настройките се пазят само на този телефон и се изтриват, когато деинсталирате приложението. Нищо не се събира, изпраща или споделя с трети страни. | Правна информация | %1$s е независимо приложение. То не съдържа търговски марки на трети страни. |
| ca | Les teves dades | La configuració es desa només en aquest telèfon i s'esborra quan desinstal·les l'app. No es recull, no s'envia ni es comparteix res amb tercers. | Avisos legals | %1$s és una app independent. No conté marques de tercers. |
| cs | Vaše data | Nastavení jsou uložena pouze v tomto telefonu a po odinstalování aplikace se smažou. Nic se neshromažďuje, neodesílá ani nesdílí s třetími stranami. | Právní informace | %1$s je nezávislá aplikace. Neobsahuje ochranné známky třetích stran. |
| da | Dine data | Dine indstillinger gemmes kun på denne telefon og slettes, når du afinstallerer appen. Intet indsamles, sendes eller deles med tredjeparter. | Juridiske oplysninger | %1$s er en uafhængig app. Den indeholder ingen tredjepartsvaremærker. |
| de | Deine Daten | Die Einstellungen werden nur auf diesem Telefon gespeichert und beim Deinstallieren der App gelöscht. Nichts wird erfasst, gesendet oder an Dritte weitergegeben. | Rechtliche Hinweise | %1$s ist eine unabhängige App. Sie enthält keine Marken Dritter. |
| el | Τα δεδομένα σας | Οι ρυθμίσεις αποθηκεύονται μόνο σε αυτό το τηλέφωνο και διαγράφονται όταν απεγκαταστήσετε την εφαρμογή. Τίποτα δεν συλλέγεται, δεν αποστέλλεται και δεν κοινοποιείται σε τρίτους. | Νομικές σημειώσεις | Το %1$s είναι ανεξάρτητη εφαρμογή. Δεν περιέχει εμπορικά σήματα τρίτων. |
| es | Tus datos | Los ajustes se guardan solo en este teléfono y se eliminan al desinstalar la app. No se recopila, envía ni comparte nada con terceros. | Avisos legales | %1$s es una app independiente. No contiene marcas de terceros. |
| et | Sinu andmed | Seaded salvestatakse ainult selles telefonis ning kustutatakse rakenduse eemaldamisel. Midagi ei koguta, saadeta ega jagata kolmandate osapooltega. | Õiguslik teave | %1$s on sõltumatu rakendus. See ei sisalda kolmandate osapoolte kaubamärke. |
| fa | داده‌های شما | تنظیمات فقط در همین تلفن ذخیره می‌شوند و با حذف برنامه پاک می‌شوند. هیچ چیزی جمع‌آوری، ارسال یا با دیگران به اشتراک گذاشته نمی‌شود. | نکات حقوقی | %1$s یک برنامه مستقل است و هیچ علامت تجاری شخص ثالثی ندارد. |
| fi | Tietosi | Asetukset tallennetaan vain tähän puhelimeen, ja ne poistetaan, kun poistat sovelluksen. Mitään ei kerätä, lähetetä eikä jaeta kolmansille osapuolille. | Oikeudelliset tiedot | %1$s on itsenäinen sovellus. Se ei sisällä kolmansien osapuolten tavaramerkkejä. |
| fr | Vos données | Les réglages sont enregistrés uniquement sur ce téléphone et supprimés lorsque vous désinstallez l'app. Rien n'est collecté, envoyé ni partagé avec des tiers. | Mentions légales | %1$s est une app indépendante. Elle ne contient aucune marque de tiers. |
| gl | Os teus datos | Os axustes gárdanse só neste teléfono e elimínanse ao desinstalar a app. Non se recolle, envía nin comparte nada con terceiros. | Avisos legais | %1$s é unha app independente. Non contén marcas de terceiros. |
| gu | તમારો ડેટા | સેટિંગ્સ ફક્ત આ જ ફોનમાં સચવાય છે અને ઍપ દૂર કરતાં ભૂંસાઈ જાય છે. કંઈ પણ એકત્ર, મોકલવામાં કે બીજા સાથે શેર કરવામાં આવતું નથી. | કાનૂની માહિતી | %1$s એક સ્વતંત્ર ઍપ છે. તેમાં ત્રીજા પક્ષના ટ્રેડમાર્ક નથી. |
| hi | आपका डेटा | सेटिंग्स सिर्फ़ इसी फ़ोन में सहेजी जाती हैं और ऐप हटाने पर मिट जाती हैं। कुछ भी इकट्ठा, भेजा या किसी और से साझा नहीं किया जाता। | कानूनी जानकारी | %1$s एक स्वतंत्र ऐप है। इसमें किसी तीसरे पक्ष के ट्रेडमार्क नहीं हैं। |
| hr | Tvoji podaci | Postavke se spremaju samo na ovom telefonu i brišu se kad deinstaliraš aplikaciju. Ništa se ne prikuplja, ne šalje niti dijeli s trećim stranama. | Pravne napomene | %1$s je neovisna aplikacija. Ne sadrži tuđe zaštitne znakove. |
| hu | Az adataid | A beállítások csak ezen a telefonon tárolódnak, és az alkalmazás eltávolításakor törlődnek. Semmit sem gyűjt, küld el vagy oszt meg harmadik féllel. | Jogi információk | A(z) %1$s független alkalmazás. Nem tartalmaz harmadik féltől származó védjegyeket. |
| in | Data Anda | Setelan hanya disimpan di ponsel ini dan dihapus saat Anda mencopot aplikasi. Tidak ada yang dikumpulkan, dikirim, atau dibagikan kepada pihak ketiga. | Catatan hukum | %1$s adalah aplikasi independen. Aplikasi ini tidak memuat merek dagang pihak ketiga. |
| is | Gögnin þín | Stillingarnar eru aðeins vistaðar í þessum síma og þeim er eytt þegar þú fjarlægir forritið. Engu er safnað, það sent eða deilt með þriðja aðila. | Lagalegar upplýsingar | %1$s er sjálfstætt forrit. Það inniheldur engin vörumerki þriðja aðila. |
| it | I tuoi dati | Le impostazioni sono salvate solo su questo telefono e vengono eliminate quando disinstalli l'app. Nulla viene raccolto, inviato o condiviso con terzi. | Note legali | %1$s è un'app indipendente. Non contiene marchi di terzi. |
| iw | הנתונים שלך | ההגדרות נשמרות רק בטלפון הזה ונמחקות כשמסירים את האפליקציה. שום דבר לא נאסף, נשלח או משותף עם צדדים שלישיים. | הערות משפטיות | %1$s היא אפליקציה עצמאית. היא אינה מכילה סימני מסחר של צדדים שלישיים. |
| ja | あなたのデータ | 設定はこのスマートフォンにのみ保存され、アプリをアンインストールすると削除されます。収集、送信、第三者との共有は一切ありません。 | 法的情報 | %1$s は独立したアプリです。第三者の商標は含みません。 |
| ka | თქვენი მონაცემები | პარამეტრები ინახება მხოლოდ ამ ტელეფონზე და იშლება აპის წაშლისას. არაფერი გროვდება, იგზავნება ან ეზიარება მესამე პირებს. | იურიდიული ინფორმაცია | %1$s დამოუკიდებელი აპია. ის არ შეიცავს მესამე პირების სავაჭრო ნიშნებს. |
| kk | Деректеріңіз | Параметрлер тек осы телефонда сақталады және қолданбаны жойғанда өшіріледі. Ешнәрсе жиналмайды, жіберілмейді және үшінші тұлғаларға берілмейді. | Құқықтық ақпарат | %1$s — тәуелсіз қолданба. Ол үшінші тараптың сауда белгілерін қамтымайды. |
| km | ទិន្នន័យរបស់អ្នក | ការកំណត់ត្រូវបានរក្សាទុកតែក្នុងទូរសព្ទនេះប៉ុណ្ណោះ ហើយត្រូវលុបនៅពេលអ្នកលុបកម្មវិធី។ គ្មានអ្វីត្រូវបានប្រមូល ផ្ញើ ឬចែករំលែកជាមួយភាគីទីបីឡើយ។ | ព័ត៌មានផ្លូវច្បាប់ | %1$s ជាកម្មវិធីឯករាជ្យ។ វាមិនមានពាណិជ្ជសញ្ញារបស់ភាគីទីបីឡើយ។ |
| kn | ನಿಮ್ಮ ಡೇಟಾ | ಸೆಟ್ಟಿಂಗ್‌ಗಳು ಈ ಫೋನ್‌ನಲ್ಲಿ ಮಾತ್ರ ಉಳಿಯುತ್ತವೆ ಮತ್ತು ಆ್ಯಪ್ ತೆಗೆದಾಗ ಅಳಿಸಲ್ಪಡುತ್ತವೆ. ಯಾವುದನ್ನೂ ಸಂಗ್ರಹಿಸುವುದಿಲ್ಲ, ಕಳುಹಿಸುವುದಿಲ್ಲ ಅಥವಾ ಬೇರೆಯವರೊಂದಿಗೆ ಹಂಚುವುದಿಲ್ಲ. | ಕಾನೂನು ಮಾಹಿತಿ | %1$s ಒಂದು ಸ್ವತಂತ್ರ ಆ್ಯಪ್. ಇದು ಮೂರನೇ ಪಕ್ಷದ ಟ್ರೇಡ್‌ಮಾರ್ಕ್‌ಗಳನ್ನು ಹೊಂದಿಲ್ಲ. |
| ko | 내 데이터 | 설정은 이 휴대폰에만 저장되며 앱을 삭제하면 함께 삭제됩니다. 어떤 정보도 수집, 전송하거나 제3자와 공유하지 않습니다. | 법적 고지 | %1$s은(는) 독립 앱입니다. 제3자 상표를 포함하지 않습니다. |
| ky | Маалыматтарыңыз | Жөндөөлөр ушул телефондо гана сакталат жана колдонмону өчүргөндө жок кылынат. Эч нерсе чогултулбайт, жөнөтүлбөйт жана үчүнчү тараптарга берилбейт. | Укуктук маалымат | %1$s — көз карандысыз колдонмо. Ал үчүнчү тараптардын соода белгилерин камтыбайт. |
| lo | ຂໍ້ມູນຂອງທ່ານ | ການຕັ້ງຄ່າຖືກເກັບໄວ້ໃນໂທລະສັບນີ້ເທົ່ານັ້ນ ແລະ ຈະຖືກລຶບເມື່ອຖອນແອັບ. ບໍ່ມີຫຍັງຖືກເກັບກຳ, ສົ່ງ ຫຼື ແບ່ງປັນກັບບຸກຄົນທີສາມ. | ຂໍ້ມູນທາງກົດໝາຍ | %1$s ເປັນແອັບອິດສະຫຼະ. ມັນບໍ່ມີເຄື່ອງໝາຍການຄ້າຂອງບຸກຄົນທີສາມ. |
| lt | Jūsų duomenys | Nustatymai saugomi tik šiame telefone ir ištrinami pašalinus programėlę. Niekas nerenkama, nesiunčiama ir nebendrinama su trečiosiomis šalimis. | Teisinė informacija | %1$s yra nepriklausoma programėlė. Joje nėra trečiųjų šalių prekių ženklų. |
| lv | Jūsu dati | Iestatījumi tiek saglabāti tikai šajā tālrunī un tiek dzēsti, kad atinstalējat lietotni. Nekas netiek vākts, sūtīts vai kopīgots ar trešajām personām. | Juridiskā informācija | %1$s ir neatkarīga lietotne. Tā nesatur trešo personu preču zīmes. |
| mk | Вашите податоци | Поставките се зачувуваат само на овој телефон и се бришат кога ќе ја деинсталирате апликацијата. Ништо не се собира, испраќа или споделува со трети страни. | Правни информации | %1$s е независна апликација. Не содржи заштитни знаци на трети страни. |
| ml | നിങ്ങളുടെ ഡാറ്റ | ക്രമീകരണങ്ങൾ ഈ ഫോണിൽ മാത്രം സൂക്ഷിക്കുന്നു, ആപ്പ് നീക്കം ചെയ്യുമ്പോൾ മായുന്നു. ഒന്നും ശേഖരിക്കുകയോ അയയ്ക്കുകയോ മറ്റുള്ളവരുമായി പങ്കിടുകയോ ചെയ്യുന്നില്ല. | നിയമപരമായ വിവരം | %1$s ഒരു സ്വതന്ത്ര ആപ്പാണ്. മൂന്നാം കക്ഷികളുടെ ട്രേഡ്‌മാർക്കുകൾ ഇതിലില്ല. |
| mn | Таны өгөгдөл | Тохиргоо зөвхөн энэ утсанд хадгалагдах ба аппыг устгахад устна. Юу ч цуглуулахгүй, илгээхгүй, гуравдагч этгээдтэй хуваалцахгүй. | Хууль зүйн мэдээлэл | %1$s бол бие даасан апп. Гуравдагч этгээдийн барааны тэмдэг агуулаагүй. |
| mr | तुमचा डेटा | सेटिंग्ज फक्त याच फोनमध्ये जतन होतात आणि ॲप काढल्यावर हटतात. काहीही गोळा, पाठवले किंवा इतरांशी शेअर केले जात नाही. | कायदेशीर माहिती | %1$s हे स्वतंत्र ॲप आहे. त्यात तृतीय पक्षाचे ट्रेडमार्क नाहीत. |
| ms | Data anda | Tetapan disimpan hanya pada telefon ini dan dipadam apabila anda menyahpasang aplikasi. Tiada apa-apa yang dikumpul, dihantar atau dikongsi dengan pihak ketiga. | Nota undang-undang | %1$s ialah aplikasi bebas. Ia tidak mengandungi tanda dagangan pihak ketiga. |
| my | သင့်ဒေတာ | ဆက်တင်များကို ဤဖုန်းတွင်သာ သိမ်းဆည်းပြီး အက်ပ်ကို ဖယ်ရှားသောအခါ ဖျက်ပစ်သည်။ မည်သည့်အရာကိုမျှ စုဆောင်းခြင်း၊ ပို့ခြင်း သို့မဟုတ် အခြားသူများနှင့် မျှဝေခြင်း မရှိပါ။ | ဥပဒေဆိုင်ရာ အချက်အလက် | %1$s သည် လွတ်လပ်သော အက်ပ်ဖြစ်သည်။ တတိယပုဂ္ဂိုလ်၏ ကုန်အမှတ်တံဆိပ်များ မပါဝင်ပါ။ |
| nb | Dine data | Innstillingene lagres bare på denne telefonen og slettes når du avinstallerer appen. Ingenting samles inn, sendes eller deles med tredjeparter. | Juridisk informasjon | %1$s er en uavhengig app. Den inneholder ingen tredjeparts varemerker. |
| ne | तपाईंको डेटा | सेटिङहरू यही फोनमा मात्र सुरक्षित हुन्छन् र एप हटाउँदा मेटिन्छन्। केही पनि सङ्कलन, पठाइँदैन वा अरूसँग साझा गरिँदैन। | कानुनी जानकारी | %1$s एउटा स्वतन्त्र एप हो। यसमा तेस्रो पक्षका ट्रेडमार्कहरू छैनन्। |
| nl | Je gegevens | Je instellingen worden alleen op deze telefoon opgeslagen en verwijderd als je de app verwijdert. Er wordt niets verzameld, verstuurd of met derden gedeeld. | Juridische informatie | %1$s is een onafhankelijke app. De app bevat geen handelsmerken van derden. |
| pa | ਤੁਹਾਡਾ ਡਾਟਾ | ਸੈਟਿੰਗਾਂ ਸਿਰਫ਼ ਇਸੇ ਫ਼ੋਨ ਵਿੱਚ ਸੰਭਾਲੀਆਂ ਜਾਂਦੀਆਂ ਹਨ ਅਤੇ ਐਪ ਹਟਾਉਣ 'ਤੇ ਮਿਟ ਜਾਂਦੀਆਂ ਹਨ। ਕੁਝ ਵੀ ਇਕੱਠਾ, ਭੇਜਿਆ ਜਾਂ ਕਿਸੇ ਨਾਲ ਸਾਂਝਾ ਨਹੀਂ ਕੀਤਾ ਜਾਂਦਾ। | ਕਾਨੂੰਨੀ ਜਾਣਕਾਰੀ | %1$s ਇੱਕ ਸੁਤੰਤਰ ਐਪ ਹੈ। ਇਸ ਵਿੱਚ ਕਿਸੇ ਤੀਜੀ ਧਿਰ ਦੇ ਟ੍ਰੇਡਮਾਰਕ ਨਹੀਂ ਹਨ। |
| pl | Twoje dane | Ustawienia są zapisane tylko w tym telefonie i znikają po odinstalowaniu aplikacji. Nic nie jest zbierane, wysyłane ani udostępniane innym. | Informacje prawne | %1$s to niezależna aplikacja. Nie zawiera cudzych znaków towarowych. |
| pt | Os seus dados | As definições ficam guardadas apenas neste telefone e são eliminadas quando desinstala a app. Nada é recolhido, enviado ou partilhado com terceiros. | Notas legais | %1$s é uma app independente. Não contém marcas de terceiros. |
| rm | Tias datas | Ils parameters vegnan memorisads mo sin quest telefon e vegnan stizzads cura che ti deinstalleschas l'app. Nagut na vegn rimnà, tramess u partà cun terzas persunas. | Indicaziuns giuridicas | %1$s è ina app independenta. Ella na cuntegna naginas marcas da terzas persunas. |
| ro | Datele dvs. | Setările sunt salvate doar pe acest telefon și sunt șterse când dezinstalați aplicația. Nimic nu este colectat, trimis sau partajat cu terți. | Mențiuni legale | %1$s este o aplicație independentă. Nu conține mărci comerciale ale terților. |
| ru | Ваши данные | Настройки хранятся только на этом телефоне и удаляются вместе с приложением. Ничего не собирается, не отправляется и не передаётся третьим лицам. | Правовая информация | %1$s — независимое приложение. Оно не содержит товарных знаков третьих лиц. |
| si | ඔබේ දත්ත | සැකසීම් මෙම දුරකථනයේ පමණක් සුරැකෙන අතර යෙදුම ඉවත් කළ විට මැකේ. කිසිවක් එකතු කිරීම, යැවීම හෝ අන් අය සමඟ බෙදා ගැනීම සිදු නොවේ. | නීතිමය තොරතුරු | %1$s ස්වාධීන යෙදුමකි. තෙවන පාර්ශ්ව වෙළඳ ලකුණු එහි නැත. |
| sk | Vaše údaje | Nastavenia sú uložené iba v tomto telefóne a po odinštalovaní aplikácie sa vymažú. Nič sa nezhromažďuje, neodosiela ani nezdieľa s tretími stranami. | Právne informácie | %1$s je nezávislá aplikácia. Neobsahuje ochranné známky tretích strán. |
| sl | Vaši podatki | Nastavitve so shranjene samo v tem telefonu in se izbrišejo, ko odstranite aplikacijo. Nič se ne zbira, pošilja ali deli s tretjimi osebami. | Pravna obvestila | %1$s je neodvisna aplikacija. Ne vsebuje blagovnih znamk tretjih oseb. |
| sr | Ваши подаци | Подешавања се чувају само на овом телефону и бришу се када деинсталирате апликацију. Ништа се не прикупља, не шаље нити дели са трећим лицима. | Правне напомене | %1$s је независна апликација. Не садржи жигове трећих лица. |
| sv | Dina data | Inställningarna sparas bara på den här telefonen och raderas när du avinstallerar appen. Inget samlas in, skickas eller delas med tredje part. | Juridisk information | %1$s är en oberoende app. Den innehåller inga varumärken från tredje part. |
| sw | Data yako | Mipangilio huhifadhiwa kwenye simu hii pekee na hufutwa unapoondoa programu. Hakuna kinachokusanywa, kutumwa wala kushirikiwa na wengine. | Maelezo ya kisheria | %1$s ni programu huru. Haina chapa za biashara za wengine. |
| ta | உங்கள் தரவு | அமைப்புகள் இந்த ஃபோனில் மட்டுமே சேமிக்கப்படும், ஆப்பை நீக்கும்போது அழிக்கப்படும். எதுவும் சேகரிக்கப்படுவதோ அனுப்பப்படுவதோ பிறருடன் பகிரப்படுவதோ இல்லை. | சட்டக் குறிப்புகள் | %1$s ஒரு சுயாதீன ஆப். மூன்றாம் தரப்பு வர்த்தக முத்திரைகள் இதில் இல்லை. |
| te | మీ డేటా | సెట్టింగ్‌లు ఈ ఫోన్‌లో మాత్రమే సేవ్ అవుతాయి, యాప్‌ను తీసివేసినప్పుడు తొలగిపోతాయి. ఏదీ సేకరించబడదు, పంపబడదు లేదా ఇతరులతో షేర్ చేయబడదు. | చట్టపరమైన సమాచారం | %1$s ఒక స్వతంత్ర యాప్. ఇందులో మూడవ పక్ష ట్రేడ్‌మార్క్‌లు లేవు. |
| th | ข้อมูลของคุณ | การตั้งค่าจะเก็บไว้ในโทรศัพท์เครื่องนี้เท่านั้น และจะถูกลบเมื่อถอนการติดตั้งแอป ไม่มีการเก็บ ส่ง หรือแชร์ข้อมูลใดๆ กับบุคคลที่สาม | ข้อมูลทางกฎหมาย | %1$s เป็นแอปอิสระ และไม่มีเครื่องหมายการค้าของบุคคลที่สาม |
| tr | Verileriniz | Ayarlarınız yalnızca bu telefonda saklanır ve uygulamayı kaldırdığınızda silinir. Hiçbir şey toplanmaz, gönderilmez veya üçüncü taraflarla paylaşılmaz. | Yasal bilgiler | %1$s bağımsız bir uygulamadır. Üçüncü taraf ticari markaları içermez. |
| uk | Ваші дані | Налаштування зберігаються лише на цьому телефоні та видаляються разом із застосунком. Нічого не збирається, не надсилається і не передається третім особам. | Правова інформація | %1$s — незалежний застосунок. Він не містить торговельних марок третіх осіб. |
| ur | آپ کا ڈیٹا | ترتیبات صرف اسی فون میں محفوظ ہوتی ہیں اور ایپ ہٹانے پر مٹ جاتی ہیں۔ کچھ بھی جمع، بھیجا یا کسی اور کے ساتھ شیئر نہیں کیا جاتا۔ | قانونی نوٹس | %1$s ایک آزاد ایپ ہے۔ اس میں کسی تیسرے فریق کے ٹریڈ مارک شامل نہیں۔ |
| vi | Dữ liệu của bạn | Cài đặt chỉ được lưu trên điện thoại này và bị xóa khi bạn gỡ ứng dụng. Không có gì được thu thập, gửi đi hay chia sẻ với bên thứ ba. | Thông tin pháp lý | %1$s là ứng dụng độc lập. Ứng dụng không chứa nhãn hiệu của bên thứ ba. |
