package com.kidsautoclipper

import android.annotation.SuppressLint
import org.json.JSONArray
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun Story3DScreen(
    storyText: String,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val sentences = remember(storyText) {
        storyText.replace("\\n", " ")
            .split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.length > 8 }
            .take(30)
            .ifEmpty { listOf("Bimo memulai petualangan di hutan ajaib.") }
    }
    val sentencesJson = remember(sentences) { JSONArray(sentences).toString() }

    val html = remember(sentencesJson) {
        """
        <!DOCTYPE html><html><head>
        <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
        <style>
          html,body{margin:0;width:100%;height:100%;overflow:hidden;background:#10233d;font-family:Arial,sans-serif}
          canvas{
  display:block;
  position:fixed;
  top:0;
  left:0;
  width:100%;
  height:100%;
  z-index:0;
}
#top,#message,#caption,#controls{
  z-index:2;
}
          #top{position:absolute;top:12px;left:10px;right:10px;text-align:center;color:white;text-shadow:0 2px 5px #000;pointer-events:none}
          #title{font-size:17px;font-weight:900} #counter{font-size:12px;color:#aee3ff;margin-top:5px}
          #caption{position:absolute;left:12px;right:12px;bottom:88px;padding:12px 14px;border-radius:15px;background:rgba(5,13,29,.78);color:white;text-align:center;font-size:14px;line-height:1.4;min-height:38px}
          #controls{position:absolute;bottom:16px;left:0;right:0;display:flex;justify-content:center;gap:7px}
          button{border:0;border-radius:12px;padding:11px 13px;background:#168bff;color:white;font-weight:bold;font-size:12px}
          #message{position:absolute;top:52px;left:0;right:0;text-align:center;color:#ffd98a;font-size:11px}
        </style></head><body>
        <div id="top"><div id="title">KIDSAUTOCLIPPER • 3D STORY</div><div id="counter">MEMUAT ADEGAN...</div></div>
        <div id="message">Setiap kalimat memiliki komposisi adegan berbeda</div>
        <div id="caption"></div>
        <div id="controls">
          <button onclick="previousScene()">◀</button>
          <button onclick="togglePlay()" id="playButton">JEDA</button>
          <button onclick="nextScene()">LANJUT ▶</button>
        </div>
        <script>
        const sentences = $sentencesJson;
        let scene,camera,renderer,clock,bunny,bird,wings=[],environment,characterModel=null;
        let index=0,playing=true,lastChange=0,action='walk';
        const duration=6;
        function mat(c){return new THREE.MeshStandardMaterial({color:c,roughness:.82});}
        function ball(parent,x,y,z,sx,sy,sz,color){let m=new THREE.Mesh(new THREE.SphereGeometry(1,20,16),mat(color));m.position.set(x,y,z);m.scale.set(sx,sy,sz);parent.add(m);return m;}
        function box(parent,x,y,z,sx,sy,sz,color){let m=new THREE.Mesh(new THREE.BoxGeometry(sx,sy,sz),mat(color));m.position.set(x,y,z);parent.add(m);return m;}
        function tree(x,z,h){let g=new THREE.Group();box(g,0,h*.25,0,.24,h*.5,.24,0x765039);ball(g,0,h*.75,0,h*.34,h*.42,h*.34,0x19794d);environment.add(g);g.position.set(x,0,z);}
        
function makeBunny(){
    let g = new THREE.Group();

    // Ekor
    ball(g, 0, .48, -.36, .13, .13, .13, 0xffffff);

    // Badan
    ball(g, 0, .62, 0, .43, .48, .34, 0xffffff);

    // Kepala
    ball(g, 0, 1.2, 0, .39, .37, .34, 0xffffff);

    // Telinga luar
    let e1 = ball(g, -.16, 1.66, 0, .11, .43, .11, 0xffffff);
    let e2 = ball(g, .16, 1.66, 0, .11, .43, .11, 0xffffff);
    e1.rotation.z = -.12;
    e2.rotation.z = .12;

    // Bagian dalam telinga
    let p1 = ball(g, -.16, 1.67, .095, .055, .30, .025, 0xffa5bd);
    let p2 = ball(g, .16, 1.67, .095, .055, .30, .025, 0xffa5bd);
    p1.rotation.z = -.12;
    p2.rotation.z = .12;

    // Mata
    ball(g, -.14, 1.25, .30, .045, .06, .035, 0x172033);
    ball(g, .14, 1.25, .30, .045, .06, .035, 0x172033);

    // Kilau mata
    ball(g, -.15, 1.27, .333, .012, .015, .009, 0xffffff);
    ball(g, .13, 1.27, .333, .012, .015, .009, 0xffffff);

    // Hidung dan mulut
    ball(g, 0, 1.12, .32, .055, .04, .035, 0xff91aa);
    ball(g, 0, 1.075, .32, .025, .035, .02, 0x754b55);

    // Pipi
    ball(g, -.25, 1.13, .27, .065, .035, .02, 0xffb5c5);
    ball(g, .25, 1.13, .27, .065, .035, .02, 0xffb5c5);

    // Baju biru
    ball(g, 0, .69, .02, .45, .32, .36, 0x258bff);

    // Bagian perut putih
    ball(g, 0, .68, .365, .23, .22, .035, 0xffffff);

    // Tangan
    ball(g, -.39, .72, .03, .12, .20, .13, 0xffffff);
    ball(g, .39, .72, .03, .12, .20, .13, 0xffffff);

    // Kaki
    ball(g, -.2, .15, .1, .17, .14, .2, 0xffffff);
    ball(g, .2, .15, .1, .17, .14, .2, 0xffffff);

    g.position.set(-1, 0, 0);
    scene.add(g);

    return g;
}

        function makeBird(){let g=new THREE.Group();ball(g,0,.48,0,.3,.32,.27,0xffd52d);ball(g,0,.55,.23,.035,.04,.03,0x111111);ball(g,.11,.55,.23,.035,.04,.03,0x111111);let w1=ball(g,-.27,.48,0,.19,.08,.17,0xffb900),w2=ball(g,.27,.48,0,.19,.08,.17,0xffb900);wings=[w1,w2];g.position.set(1,.25,0);scene.add(g);return g;}
        function clearEnvironment(){while(environment.children.length){let o=environment.children.pop();if(o.geometry)o.geometry.dispose();if(o.material)o.material.dispose();}}
        function makeEnvironment(type,n){
          clearEnvironment();
          const colors={forest:[0x142c45,0x1d5a3d],river:[0x153b5b,0x246b78],home:[0x3c3153,0x63834b],cave:[0x161c31,0x45445a],sky:[0x385b8b,0x75a8c9],garden:[0x28513d,0x5a9b55],food:[0x6a4932,0x638448]};
          let c=colors[type]||colors.forest;scene.background=new THREE.Color(c[0]);scene.fog=new THREE.Fog(c[0],10,26);
          let ground=box(environment,0,-.18,-2,30,.25,24,c[1]);
          if(type==='river'){
            let water=box(environment,0,.01,-1,7,.035,8,0x269bd0);water.rotation.y=-.12;
            for(let i=0;i<5;i++){ball(environment,-2+i, .12,-1-i*.7,.35,.06,.55,0x8c9295);}
          }else if(type==='home'){
            box(environment,2,.75,-2,2.4,1.5,1.8,0xe6b77c);
            let roof=new THREE.Mesh(new THREE.ConeGeometry(1.8,.9,4),mat(0x9b463c));roof.position.set(2,1.95,-2);roof.rotation.y=Math.PI/4;environment.add(roof);
            box(environment,2,.45,-1.05,.48,.9,.08,0x65432d);
          }else if(type==='cave'){
            ball(environment,0,1.5,-3,3.2,2.1,1.1,0x55566b);
            box(environment,0,.1,-1.9,2.2,.15,2,0x171c2b);
          }else if(type==='sky'){
            for(let i=0;i<5;i++)ball(environment,-4+i*2,3+(i%2),-4,.8,.35,.5,0xe9f5ff);
          }else if(type==='food'){
            box(environment,0,.25,-1,2.4,.12,1.2,0x8b552e);
            ball(environment,0,.55,-1,.38,.28,.38,0xff7b28);
            for(let i=0;i<4;i++)ball(environment,-.65+i*.42,.48,-.9,.13,.12,.13,0xffd94c);
          }else{
            for(let i=0;i<13;i++)tree((i%2?1:-1)*(2.8+(i%4)*.8),-3-(i%5)*1.3,2.7+(i%3)*.5);
            if(type==='garden'){for(let i=0;i<12;i++)ball(environment,-3+(i%6),.15,-1-(i%3),.12,.2,.12,0xffd85c);}
          }
          for(let i=0;i<18;i++)ball(environment,(Math.sin(i*9+n)*5),.08,-3-(i%5),.07,.08,.07,0xffe18a);
        }
        function classify(text){let s=text.toLowerCase();if(/sungai|air|danau|berenang|menyeberang/.test(s))return 'river';if(/rumah|pulang|pintu|kamar/.test(s))return 'home';if(/gua|gelap|batu besar|terowongan/.test(s))return 'cave';if(/terbang|langit|awan|burung mengepak/.test(s))return 'sky';if(/makan|wortel|buah|minum/.test(s))return 'food';if(/bunga|taman|kupu|kebun/.test(s))return 'garden';return 'forest';}
        function chooseAction(text){let s=text.toLowerCase();if(/tolong|menolong|membantu|kesulitan|jatuh/.test(s))return 'help';if(/terbang|mengepak/.test(s))return 'fly';if(/lari|berlari|mengejar/.test(s))return 'run';if(/lompat|melompat/.test(s))return 'jump';if(/senang|bahagia|tertawa|gembira/.test(s))return 'happy';if(/tidur|beristirahat/.test(s))return 'rest';return 'walk';}
        function setScene(n){index=(n+sentences.length)%sentences.length;let text=sentences[index];let type=classify(text);action=chooseAction(text);makeEnvironment(type,index);bunny.position.set(-1+(index%3)*.16,0,0);bird.position.set(1,.25,0);camera.position.set(Math.sin(index*.8)*.65,3.2,8.5+((index%2)*.4));camera.lookAt(0,1,0);document.getElementById('counter').innerText='ADEGAN '+(index+1)+' / '+sentences.length+' • '+type.toUpperCase();document.getElementById('caption').innerText=text;lastChange=clock.getElapsedTime();}
        function nextScene(){setScene(index+1);}function previousScene(){setScene(index-1);}
        
function init(){
    scene = new THREE.Scene();

    camera = new THREE.PerspectiveCamera(
        48,
        innerWidth / innerHeight,
        0.1,
        100
    );

    camera.position.set(0, 3.2, 8.5);
    camera.lookAt(0, 1, 0);

    // Buat renderer terlebih dahulu
    renderer = new THREE.WebGLRenderer({
        antialias: true,
        alpha: false,
        powerPreference: 'high-performance'
    });

    renderer.setClearColor(0x10233d, 1);
    renderer.setPixelRatio(Math.min(devicePixelRatio, 1.7));
    renderer.setSize(innerWidth, innerHeight);

    document.body.insertBefore(
        renderer.domElement,
        document.body.firstChild
    );

    scene.add(
        new THREE.HemisphereLight(0xc4e4ff, 0x34452e, 2)
    );

    let light = new THREE.DirectionalLight(0xffffff, 2.2);
    light.position.set(-4, 8, 5);
    scene.add(light);

    environment = new THREE.Group();
    scene.add(environment);

    bunny = makeBunny();
    bird = makeBird();

    clock = new THREE.Clock();
    setScene(0);

    window.addEventListener('resize', resize);
    animate();
}

function resize(){
    if (!renderer || !camera) return;

    camera.aspect = innerWidth / innerHeight;
    camera.updateProjectionMatrix();

    renderer.setSize(innerWidth, innerHeight);
}

        function animate(){requestAnimationFrame(animate);let t=clock.getElapsedTime();if(playing){if(t-lastChange>duration)nextScene();let v=Math.sin(t*4);bunny.position.y=action==='jump'?Math.abs(v)*.8:action==='rest'?-.08:Math.abs(v)*.12;if(action==='run'){bunny.position.x=-1+Math.sin(t*3)*.65;}else if(action==='help'){bunny.rotation.z=Math.sin(t*2)*.12;}else if(action==='happy'){bunny.rotation.y=Math.sin(t*3)*.4;}else{bunny.rotation.y=Math.sin(t*.8)*.12;}bird.position.y=.25+Math.sin(t*3)*.15;bird.position.x=action==='fly'?Math.sin(t*1.7)*1.3:1+Math.sin(t*.7)*.2;if(wings.length===2){wings[0].rotation.z=Math.sin(t*12)*.5;wings[1].rotation.z=-Math.sin(t*12)*.5;}}
          if(characterModel){
    characterModel.position.y =
        action==='jump' ? Math.abs(Math.sin(t*4))*.22 : Math.sin(t*2)*.035;

    characterModel.rotation.y = Math.sin(t*.7)*.045;
}
          renderer.render(scene,camera);}
        function setStatus(text) {
    document.getElementById('message').innerText = text;
}

window.onerror = function(message, source, line) {
    setStatus('Error animasi: ' + message + ' (baris ' + line + ')');
    return true;
};

function loadScriptFallback(urls, done) {
    let i = 0;

    function tryNext() {
        if (i >= urls.length) {
            done(false);
            return;
        }

        let script = document.createElement('script');
        script.src = urls[i++];
        script.onload = () => done(true);
        script.onerror = () => {
            script.remove();
            tryNext();
        };

        document.head.appendChild(script);
    }

    tryNext();
}

function loadCharacterModel() {
    setStatus('Memuat karakter Bimo dan Pipi...');

    const loader = new THREE.GLTFLoader();

    loader.load(
        'https://appassets.androidplatform.net/assets/Bimo_Pipi_Characters.glb',
        function(gltf) {
            const root = gltf.scene;

            const bounds = new THREE.Box3().setFromObject(root);
            const size = bounds.getSize(new THREE.Vector3());
            const largest = Math.max(size.x, size.y, size.z) || 1;

            root.scale.setScalar(3.2 / largest);

            const fitted = new THREE.Box3().setFromObject(root);
            const center = fitted.getCenter(new THREE.Vector3());

            root.position.x -= center.x;
            root.position.z -= center.z;
            root.position.y -= fitted.min.y;

            characterModel = new THREE.Group();
            characterModel.add(root);
            scene.add(characterModel);

            bunny.visible = false;
            bird.visible = false;

            setStatus('Bimo dan Pipi berhasil dimuat!');
        },
        undefined,
        function(error) {
    console.error('GLB gagal dimuat:', error);
    setStatus('GLB ERROR: ' + (error.message || error));
}
    );
}

function loadThree() {
    setStatus('Memuat mesin animasi 3D...');

    const coreUrls = [
        'https://cdn.jsdelivr.net/npm/three@0.128.0/build/three.min.js',
        'https://unpkg.com/three@0.128.0/build/three.min.js'
    ];

    const loaderUrls = [
        'https://cdn.jsdelivr.net/npm/three@0.128.0/examples/js/loaders/GLTFLoader.js',
        'https://unpkg.com/three@0.128.0/examples/js/loaders/GLTFLoader.js'
    ];

    loadScriptFallback(coreUrls, function(coreLoaded) {
        if (!coreLoaded || !window.THREE) {
            setStatus('Mesin 3D gagal dimuat. Periksa internet.');
            return;
        }

        loadScriptFallback(loaderUrls, function(loaderLoaded) {
            if (!loaderLoaded || !THREE.GLTFLoader) {
                setStatus('Loader GLB gagal dimuat.');
                try {
                    init();
                } catch(e) {
                    setStatus('WebGL error: ' + e.message);
                }
                return;
            }

            try {
                init();
                loadCharacterModel();
                setStatus('Menyiapkan karakter 3D...');
            } catch(e) {
                setStatus('WebGL error: ' + e.message);
            }
        });
    });
}

function togglePlay() {
playing = !playing;

    document.getElementById('playButton').innerText =
        playing ? 'JEDA' : 'PUTAR';
}

window.addEventListener('load', loadThree);
        </script></body></html>
        """.trimIndent()
    }

    var webView by remember { mutableStateOf<WebView?>(null) }
    DisposableEffect(Unit) {
        onDispose { webView?.stopLoading(); webView?.destroy(); webView = null }
    }
    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF080D1B))) {
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth().padding(8.dp)) {
            Text("KEMBALI KE KIDS AUTO CLIPPER")
        }
        AndroidView(
            modifier = Modifier.fillMaxWidth().weight(1f),
            factory = { context ->

    val assetLoader = WebViewAssetLoader.Builder()
        .addPathHandler(
            "/assets/",
            WebViewAssetLoader.AssetsPathHandler(context)
        )
        .build()

    WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.allowFileAccess = true
                    settings.domStorageEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
                    webChromeClient = object : WebChromeClient() {
    override fun onConsoleMessage(
        consoleMessage: android.webkit.ConsoleMessage
    ): Boolean {
        android.util.Log.e(
            "KIDS3D",
            consoleMessage.message()
        )
        return true
    }
}

webViewClient = object : WebViewClient() {

    override fun shouldInterceptRequest(
        view: WebView,
        request: android.webkit.WebResourceRequest
    ): android.webkit.WebResourceResponse? {
        return assetLoader.shouldInterceptRequest(request.url)
    }
    override fun onReceivedError(
        view: WebView,
        request: android.webkit.WebResourceRequest,
        error: android.webkit.WebResourceError
    ) {
        android.util.Log.e(
            "KIDS3D",
            "Web error: ${error.description}"
        )
    }
}
                   loadDataWithBaseURL(
    "https://appassets.androidplatform.net/",
    html,
    "text/html",
    "UTF-8",
    null
) 
                    webView = this
                }
            }
        )
    }
}
