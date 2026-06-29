<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <title>Minecraft Ultra Mini Fix</title>
    <style>
        body { margin: 0; overflow: hidden; background: #0b0b0b; font-family: monospace; user-select: none; color: white; display: flex; flex-direction: column; align-items: center; justify-content: center; height: 100vh; }
        #container { background: #1a1a1a; padding: 6px; border: 3px solid #fff; border-radius: 4px; box-shadow: 0 0 15px rgba(0,0,0,0.7); position: relative; }
        canvas { background: #7ec0ee; display: block; border: 1px solid #444; }
        #info { position: absolute; top: 10px; left: 10px; background: rgba(0,0,0,0.8); padding: 5px; font-size: 9px; line-height: 1.2; pointer-events: none; border-radius: 2px; }
        #hotbar { display: flex; justify-content: center; background: #222; padding: 2px; border-top: 2px solid #fff; }
        .slot { width: 24px; height: 24px; margin: 0 2px; border: 2px solid #444; display: flex; align-items: center; justify-content: center; font-weight: bold; font-size: 10px; cursor: pointer; }
        .slot.active { border-color: #fff; background: rgba(255,255,255,0.3); }
    </style>
</head>
<body>

    <div id="container">
        <div id="info">
            WASD: Mover Steve<br>
            ESPACIO: Saltar<br>
            Clic Izq: Romper bloque<br>
            Clic Der: Apilar abajo
        </div>
        <canvas id="c" width="360" height="240"></canvas>
        <div id="hotbar">
            <div class="slot active" style="background: #557a2b;">1</div>
            <div class="slot" style="background: #866043;">2</div>
            <div class="slot" style="background: #808080;">3</div>
            <div class="slot" style="background: #a07040;">4</div>
        </div>
    </div>

<script>
    const canvas = document.getElementById("c"), ctx = canvas.getContext("2d");

    // Dimensiones estables y mapa ultra optimizado
    const bW = 16, bH = 8; 
    const mapX = 16, mapZ = 6; 
    let camX = 180, camY = 60;
    let world = {};

    const blocks = {
        1: { top: "#557a2b", side: "#3e591f" }, // Pasto
        2: { top: "#866043", side: "#5a402c" }, // Tierra
        3: { top: "#808080", side: "#5c5c5c" }, // Piedra
        4: { top: "#a07040", side: "#6e4d2c" }  // Madera
    };
    let selected = 1;

    // Inicialización del terreno corregida: 3=Piedra, 2=Tierra, 1=Pasto
    for (let x = 0; x < mapX; x++) {
        for (let z = 0; z < mapZ; z++) {
            world[`${x},${z}`] = [3, 2, 1]; 
        }
    }

    // Datos físicos de Steve
    let steve = { x: 4, y: 3, z: 2, vx: 0, vy: 0, isGrounded: false };
    let keys = {};

    window.addEventListener("keydown", e => {
        keys[e.code] = true;
        if(e.key >= 1 && e.key <= 4) {
            selected = parseInt(e.key);
            document.querySelectorAll('.slot').forEach((s, i) => s.classList.toggle('active', i === selected-1));
        }
    });
    window.addEventListener("keyup", e => keys[e.code] = false);

    function toScreen(x, y, z) {
        return {
            x: (x - z) * bW + camX,
            y: (x + z) * (bH / 2) - (y * 7) + camY
        };
    }

    function drawBlock(x, y, z, type) {
        let c = blocks[type];
        if (!c) return;
        let pt = toScreen(x, y, z);

        // Cara Superior
        ctx.fillStyle = c.top;
        ctx.beginPath(); ctx.moveTo(pt.x, pt.y); ctx.lineTo(pt.x + bW, pt.y + bH / 2); ctx.lineTo(pt.x, pt.y + bH); ctx.lineTo(pt.x - bW, pt.y + bH / 2); ctx.fill();

        // Caras Laterales
        ctx.fillStyle = c.side;
        ctx.beginPath(); ctx.moveTo(pt.x - bW, pt.y + bH / 2); ctx.lineTo(pt.x, pt.y + bH); ctx.lineTo(pt.x, pt.y + bH + 7); ctx.lineTo(pt.x - bW, pt.y + bH / 2 + 7); ctx.fill();
        ctx.beginPath(); ctx.moveTo(pt.x, pt.y + bH); ctx.lineTo(pt.x + bW, pt.y + bH / 2); ctx.lineTo(pt.x + bW, pt.y + bH / 2 + 7); ctx.lineTo(pt.x, pt.y + bH + 7); ctx.fill();

        ctx.strokeStyle = "rgba(0,0,0,0.15)";
        ctx.stroke();
    }

    function drawSteve() {
        let pt = toScreen(steve.x, steve.y, steve.z);
        ctx.fillStyle = "#00a8b5"; ctx.fillRect(pt.x - 3, pt.y - 10, 6, 7); // Camisa
        ctx.fillStyle = "#3c448c"; ctx.fillRect(pt.x - 3, pt.y - 3, 6, 5);   // Pantalón
        ctx.fillStyle = "#c18e74"; ctx.fillRect(pt.x - 2, pt.y - 15, 4, 5);  // Cabeza
    }

    // Interacción clic para apilado vertical (Fila India)
    canvas.addEventListener("mousedown", e => {
        let rect = canvas.getBoundingClientRect();
        let mX = e.clientX - rect.left;
        let mY = e.clientY - rect.top;

        for (let x = mapX - 1; x >= 0; x--) {
            for (let z = 0; z < mapZ; z++) {
                let stack = world[`${x},${z}`];
                if (!stack || stack.length === 0) continue;
                
                let pt = toScreen(x, stack.length, z);
                
                if (Math.abs(mX - pt.x) < bW && Math.abs(mY - (pt.y + bH/2)) < bH) {
                    if (e.button === 0) { 
                        stack.pop(); // Clic izquierdo quita el bloque de arriba
                    } else if (e.button === 2) { 
                        stack.unshift(selected); // Clic derecho inyecta en la base (Fila india hacia abajo)
                        if (Math.round(steve.x) === x && Math.round(steve.z) === z) steve.y++;
                    }
                    return;
                }
            }
        }
    });
    canvas.addEventListener("contextmenu", e => e.preventDefault());

    function update() {
        if (keys["KeyA"]) steve.x -= 0.05;
        if (keys["KeyD"]) steve.x += 0.05;
        if (keys["KeyW"]) steve.z -= 0.05;
        if (keys["KeyS"]) steve.z += 0.05;

        if (keys["Space"] && steve.isGrounded) { steve.vy = 0.15; steve.isGrounded = false; }

        steve.x = Math.max(0, Math.min(mapX - 1, steve.x));
        steve.z = Math.max(0, Math.min(mapZ - 1, steve.z));

        steve.vy = steve.isGrounded ? 0 : steve.vy - 0.01;
        steve.y += steve.vy;

        let stack = world[`${Math.round(steve.x)},${Math.round(steve.z)}`];
        let groundLevel = stack ? stack.length : 0;

        if (steve.y <= groundLevel) {
            steve.y = groundLevel; steve.vy = 0; steve.isGrounded = true;
        } else if (steve.y > groundLevel + 0.1) {
            steve.isGrounded = false;
        }

        // Posición de cámara fija y fluida
        camX += (180 - (steve.x - steve.z) * bW - camX) * 0.1;
        camY += (110 + (steve.y * 7) - ((steve.x + steve.z) * (bH / 2)) - camY) * 0.1;

        ctx.clearRect(0, 0, canvas.width, canvas.height);

        // Renderizado secuencial controlado
        for (let x = 0; x < mapX; x++) {
            for (let z = 0; z < mapZ; z++) {
                if (Math.round(steve.x) === x && Math.round(steve.z) === z) drawSteve();
                let stack = world[`${x},${z}`];
                if (stack) {
                    for (let y = 0; y < stack.length; y++) {
                        drawBlock(x, y + 1, z, stack[y]);
                    }
                }
            }
        }
        requestAnimationFrame(update);
    }
    update();
</script>
</body>
</html>
