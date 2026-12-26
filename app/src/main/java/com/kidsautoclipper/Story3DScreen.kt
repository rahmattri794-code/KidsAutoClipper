
package com.kidsautoclipper

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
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
fun Story3DScreen(onBack: () -> Unit) {
    BackHandler { onBack() }

    val html = remember {
        """
        <!DOCTYPE html>
        <html>
        <head>
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <style>
          html,body { margin:0; width:100%; height:100%; overflow:hidden;
            background:radial-gradient(circle at 50% 25%,#203c70 0%,#101d39 55%,#080d1b 100%); font-family:Arial, sans-serif; }
          canvas { display:block; }
          #controls { position:absolute; bottom:18px; left:0; right:0;
            display:flex; justify-content:center; gap:12px; }
          button { border:1px solid rgba(255,255,255,.18); border-radius:16px; padding:14px 24px;
            background:linear-gradient(135deg,#168bff,#7657ed); color:white; font-weight:800; font-size:14px;
            box-shadow:0 8px 24px rgba(22,139,255,.28); }
          #title { position:absolute; top:16px; left:0; right:0;
            text-align:center; color:white; font-weight:bold;
            text-shadow:0 2px 5px #000; font-size:18px; letter-spacing:1px; }
          #message { position:absolute; top:46px; left:0; right:0;
            text-align:center; color:#dceaff; font-size:12px; }
        </style>
        </head>
        <body>
        <div id="title">KIDSAUTOCLIPPER • 3D STORY WORLD</div>
        <div id="message">Hutan Cahaya Bulan</div>
        <div id="controls">
          <button onclick="toggleAnimation()" id="playButton">JEDA</button>                                                        
             <button onclick="resetScene()">ULANGI</button>
             </div>
<script>
let scene, camera, renderer, bunny, bird, wings = [];
let running = true, clock;

function showError(message) {
  document.getElementById('message').innerText =
    'GAGAL MEMUAT 3D: ' + message;
}

function loadThree() {
  const urls = [
    'https://cdnjs.cloudflare.com/ajax/libs/three.js/0.152.2/three.min.js',
    'https://cdn.jsdelivr.net/npm/three@0.152.2/build/three.min.js'
  ];

  let index = 0;

  function tryNext() {
    if (window.THREE) {
      clock = new THREE.Clock();
      try {
        init();
      } catch (error) {
        showError(error.message);
      }
      return;
    }

    if (index >= urls.length) {
      showError('Three.js gagal dimuat. Periksa koneksi internet.');
      return;
    }

    const script = document.createElement('script');
    script.src = urls[index++];
    script.onload = tryNext;
    script.onerror = tryNext;
    document.head.appendChild(script);
  }

  tryNext();
}       
        function mat(color) {
          return new THREE.MeshStandardMaterial({
            color: color, roughness: 0.8
          });
        }

        function sphere(parent, x,y,z,sx,sy,sz,color) {
          const mesh = new THREE.Mesh(
            new THREE.SphereGeometry(1,24,18), mat(color));
          mesh.position.set(x,y,z);
          mesh.scale.set(sx,sy,sz);
          parent.add(mesh);
          return mesh;
        }

        function makeTree(x,z,h) {
          const trunk = new THREE.Mesh(
            new THREE.CylinderGeometry(.13,.2,h*.55,8),
            mat(0x765039));
          trunk.position.set(x,h*.275,z);
          scene.add(trunk);

          const leaves = new THREE.Mesh(
            new THREE.ConeGeometry(h*.32,h*.75,9),
            mat(0x176b50));
          leaves.position.set(x,h*.78,z);
          scene.add(leaves);
        }

        function createBunny() {
          const group = new THREE.Group();

          sphere(group,0,0.65,0,.48,.52,.38,0xffffff);
          sphere(group,0,1.25,0,.40,.39,.36,0xffffff);

          const ear1 = sphere(group,-.19,1.78,0,.12,.48,.12,0xffffff);
          const ear2 = sphere(group,.19,1.78,0,.12,.48,.12,0xffffff);
          ear1.rotation.z=-.12;
          ear2.rotation.z=.12;

          sphere(group,-.14,1.3,.32,.045,.055,.035,0x202030);
          sphere(group,.14,1.3,.32,.045,.055,.035,0x202030);
          sphere(group,0,1.18,.36,.07,.05,.04,0xffa2ad);

          // Hoodie biru
          sphere(group,0,.72,.02,.49,.34,.40,0x278cff);
          sphere(group,0,.82,.39,.11,.12,.04,0xdceaff);

          // Kaki
          sphere(group,-.24,.17,.12,.18,.16,.23,0xffffff);
          sphere(group,.24,.17,.12,.18,.16,.23,0xffffff);

          group.position.set(-1.1,0,0);
          scene.add(group);
          return group;
        }

        function createBird() {
          const group = new THREE.Group();

          sphere(group,0,.48,0,.34,.38,.30,0xffd928);
          sphere(group,0,.25,.26,.18,.12,.18,0xffe95c);

          sphere(group,-.12,.58,.26,.045,.055,.035,0x171717);
          sphere(group,.12,.58,.26,.045,.055,.035,0x171717);

          const beak = new THREE.Mesh(
            new THREE.ConeGeometry(.09,.2,5),
            mat(0xff8a21));
          beak.rotation.x=Math.PI/2;
          beak.position.set(0,.43,.36);
          group.add(beak);

          const leftWing = sphere(
            group,-.31,.48,0,.20,.09,.20,0xffb900);
          const rightWing = sphere(
            group,.31,.48,0,.20,.09,.20,0xffb900);

          wings=[leftWing,rightWing];
          group.position.set(1.1,.4,0);
          scene.add(group);
          return group;
        }

        function init() {
          scene = new THREE.Scene();
          scene.background = new THREE.Color(0x14264a);
          scene.fog = new THREE.Fog(0x14264a,9,24);

          camera = new THREE.PerspectiveCamera(
            48, window.innerWidth/window.innerHeight,.1,100);
          camera.position.set(0,3.4,8);
          camera.lookAt(0,1,0);

          renderer = new THREE.WebGLRenderer({antialias:true});
          renderer.setPixelRatio(Math.min(window.devicePixelRatio,2));
          renderer.setSize(window.innerWidth,window.innerHeight);
          renderer.shadowMap.enabled=true;
          document.body.appendChild(renderer.domElement);

          scene.add(new THREE.HemisphereLight(0xb9d8ff,0x29452c,2));

          const moonLight = new THREE.DirectionalLight(0xffffff,2);
          moonLight.position.set(-4,8,5);
          scene.add(moonLight);

          // Bulan
          sphere(scene,3.5,5,-5,.75,.75,.75,0xfff0b0);

          // Tanah
          const ground = new THREE.Mesh(
            new THREE.PlaneGeometry(40,40),
            mat(0x214c39));
          ground.rotation.x=-Math.PI/2;
          ground.position.y=-.02;
          scene.add(ground);

          // Pepohonan
          for(let i=0;i<16;i++) {
            const side=i%2===0 ? -1 : 1;
            makeTree(side*(3.3+(i%4)*.9),-2-(i%5)*1.5,2.8+(i%3));
          }

          // Bintang
          for(let i=0;i<55;i++) {
            const star=sphere(scene,
              (Math.random()-.5)*16,
              3+Math.random()*5,
              -7-Math.random()*3,
              .035,.035,.035,0xfff4c2);
          }

          bunny=createBunny();
          bird=createBird();

          window.addEventListener('resize',resize);
          animate();
        }

        function resize() {
          camera.aspect=window.innerWidth/window.innerHeight;
          camera.updateProjectionMatrix();
          renderer.setSize(window.innerWidth,window.innerHeight);
        }

        function animate() {
          requestAnimationFrame(animate);
          const t=clock.getElapsedTime();

          if(running) {
            bunny.position.y=Math.abs(Math.sin(t*2.2))*.17;
            bunny.rotation.y=Math.sin(t*.5)*.12;

            bird.position.y=.4+Math.sin(t*3)*.12;
            bird.position.x=1.1+Math.sin(t*.7)*.22;

            if(wings.length===2) {
              wings[0].rotation.z=Math.sin(t*12)*.55;
              wings[1].rotation.z=-Math.sin(t*12)*.55;
            }
          }

          renderer.render(scene,camera);
        }

        function toggleAnimation() {
          running=!running;
          document.getElementById('playButton').innerText=
            running ? 'JEDA' : 'MULAI';
        }

        function resetScene() {
          clock.start();
          running=true;
          document.getElementById('playButton').innerText='JEDA';
        }
              
window.addEventListener('load', function() {
    document.getElementById('message').innerText = 'MULAI MEMUAT 3D...';
    loadThree();
});

setTimeout(function() {
    if (!window.THREE) {
        showError('Three.js tidak berhasil dimuat dari CDN.');
    }
}, 10000);
</script>
</body>
</html>
""".trimIndent()
}
 var webView by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            webView?.stopLoading()
            webView?.destroy()
            webView = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF080D1B))
    ) {
        Button(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            Text("KEMBALI KE KIDS AUTO CLIPPER")
        }

        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
                    settings.domStorageEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    webChromeClient = WebChromeClient()
                    webViewClient = WebViewClient()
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
