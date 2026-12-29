import { Match, modes, pieces } from "./engine.js";

const colors = {
    I: "#53dccb", J: "#7c9bff", L: "#ffad67", O: "#f5d46b",
    S: "#a9e477", T: "#c499ff", Z: "#ff829a", G: "#78879b"
};
const byId = id => document.getElementById(id);
const keys = {
    KeyA: [0, "left"], KeyD: [0, "right"], KeyW: [0, "rotate"],
    KeyS: [0, "down"], KeyF: [0, "drop"], KeyQ: [0, "hold"],
    ArrowLeft: [1, "left"], ArrowRight: [1, "right"], ArrowUp: [1, "rotate"],
    ArrowDown: [1, "down"], Enter: [1, "drop"], ShiftLeft: [1, "hold"],
    ShiftRight: [1, "hold"]
};
const held = new Map();
const commands = [];
let match;
let state = "menu";
let timer;

function preview(canvas, name, color = colors[name]) {
    const ctx = canvas.getContext("2d");
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    canvas.setAttribute("aria-label", name || "Empty");
    if (!name) return;
    const cells = pieces[name][0];
    const width = Math.max(...cells.map(([x]) => x)) + 1;
    const top = Math.min(...cells.map(([, y]) => y));
    const size = canvas.height === 80 ? 20 : 13;
    const left = (canvas.width - width * size) / 2;
    const offset = (canvas.height - 2 * size) / 2;
    ctx.fillStyle = color;
    for (const [x, y] of cells) {
        ctx.fillRect(left + x * size, offset + (y - top) * size, size - 2, size - 2);
    }
}

preview(document.querySelector('[data-piece="S"]'), "S", "#72e2ca");
preview(document.querySelector('[data-piece="Z"]'), "Z", "#91b4ff");
const panels = ["W Rotate · F Hard drop · Q Hold",
    "← / → Move · ↑ Rotate · ↓ Drop\nEnter Hard drop · Shift Hold"].map((controls, i) => {
    const panel = byId("player").content.firstElementChild.cloneNode(true);
    panel.querySelector("h3").textContent = "Player " + (i + 1);
    panel.querySelector(".keys").textContent = controls;
    panel.querySelector(".board").setAttribute("aria-label", "Player " + (i + 1) + " board");
    byId("boards").append(panel);
    return panel;
});

const movement = document.createElement("div");
movement.className = "movement";
panels[0].querySelector(".keys").before(movement);
const movementButtons = {};
for (const [code, label] of [["KeyA", "A ←"], ["KeyS", "S ↓"], ["KeyD", "D →"]]) {
    const button = document.createElement("button");
    button.textContent = label;
    button.type = "button";
    button.onclick = () => {
        if (state !== "playing") return;
        byId("game").focus({ preventScroll: true });
        moveFirstPlayer(code);
    };
    movementButtons[code] = button;
    movement.append(button);
}

function moveFirstPlayer(code) {
    match.players[0].act(keys[code][1]);
    const button = movementButtons[code];
    button.classList.add("pressed");
    clearTimeout(button.highlight);
    button.highlight = setTimeout(() => button.classList.remove("pressed"), 180);
    render();
}

function paintBoard(canvas, player, message) {
    const ctx = canvas.getContext("2d");
    const size = 21;
    for (let y = 0; y < 20; y++) {
        for (let x = 0; x < 10; x++) {
            ctx.fillStyle = colors[player.board[y][x]] || "#1d293c";
            ctx.fillRect(x * size, y * size, size - 1, size - 1);
        }
    }
    if (!player.over) {
        const landing = player.landing();
        ctx.strokeStyle = ctx.fillStyle = colors[player.piece];
        for (const [x, y] of pieces[player.piece][player.turn]) {
            const left = (player.x + x) * size;
            ctx.strokeRect(left + 3, (landing + y) * size + 3, size - 7, size - 7);
            ctx.fillRect(left, (player.y + y) * size, size - 1, size - 1);
        }
    }
    if (player.incoming.length) {
        ctx.fillStyle = "#f5d46b";
        const height = Math.min(20, player.incoming.length) * size;
        ctx.fillRect(0, canvas.height - height, 4, height);
    }
    if (message) {
        ctx.fillStyle = "#0b111dba";
        ctx.fillRect(0, 0, canvas.width, canvas.height);
        ctx.fillStyle = "#fff";
        ctx.textAlign = "center";
        ctx.font = "bold 22px system-ui";
        ctx.fillText(message, canvas.width / 2, canvas.height / 2);
    }
}

function render() {
    const master = match.mode === modes.master;
    const result = match.finished ? match.winner : match.result;
    panels.forEach((panel, i) => {
        const player = match.players[i];
        const message = state === "ready" ? "Ready" : state === "paused" ? "Paused"
            : state !== "ended" ? "" : result === 0 ? "Draw" : result === i + 1 ? "Winner" : "Defeat";
        paintBoard(panel.querySelector(".board"), player, message);
        panel.querySelector(".score").textContent = "Score " + player.score;
        panel.querySelector(".lines").textContent = "Lines " + player.lines;
        panel.querySelector(".level").hidden = !match.mode.faster;
        panel.querySelector(".level").textContent = "Level " + (1 + Math.floor(player.lines / 10));
        panel.querySelector(".incoming").hidden = !match.mode.attacks;
        panel.querySelector(".incoming").textContent = "Incoming " + player.incoming.length;
        panel.querySelector(".attack").hidden = !match.mode.attacks;
        panel.querySelector(".attack").textContent = "Sent " + player.sent + " · Blocked " + player.blocked;
        panel.querySelector(".combo").hidden = !master;
        panel.querySelector(".combo").textContent = "Combo " + player.combo;
        panel.querySelector(".notice").textContent = player.flash ? player.notice : "";
        const hold = panel.querySelector(".hold");
        hold.style.opacity = player.holdUsed ? 0.5 : 1;
        preview(hold, player.held);
        panel.querySelectorAll(".preview").forEach((canvas, index) => preview(canvas, player.next[index]));
    });
}

function show(page) {
    document.querySelectorAll("main > section").forEach(section => section.hidden = section.id !== page);
}

function changeState(next) {
    clearInterval(timer);
    held.clear();
    commands.length = 0;
    state = next;
    if (state === "menu") {
        match = null;
        show("menu");
        return;
    }
    show("game");
    byId("round").textContent = match.mode.title + (match.mode === modes.master
        ? " · Round " + match.round + " / 3 · Wins " + match.wins.join(" – ") : "");
    const result = match.finished ? match.winner : match.result;
    const summary = result === 0 ? "Draw" : "Player " + result + " wins!";
    byId("status").textContent = {
        ready: "Both players ready?",
        playing: "P Pause · Esc Menu",
        paused: "Paused",
        ended: (match.finished ? "Match over" : "Round over") + " · " + summary
    }[state];
    byId("start").hidden = state !== "ready";
    byId("pause").hidden = state !== "playing" && state !== "paused";
    byId("pause").textContent = state === "paused" ? "Resume" : "Pause";
    byId("next").hidden = state !== "ended" || match.finished;
    byId("restart").textContent = match.finished ? "Play again" : "Restart";
    for (const button of Object.values(movementButtons)) {
        button.disabled = state !== "playing";
        button.classList.remove("pressed");
    }
    render();
    if (state === "playing") {
        byId("game").focus({ preventScroll: true });
        timer = setInterval(tick, 20);
    }
}

function tick() {
    for (const [index, action] of commands) match.players[index].act(action);
    commands.length = 0;
    for (const key of held.values()) {
        key.remaining -= 20;
        if (key.remaining <= 0) {
            match.players[key.index].act(key.action);
            key.remaining += 65;
        }
    }
    match.advance(20);
    if (match.result !== null) changeState("ended");
    else render();
}

function start(mode) {
    match = new Match(mode);
    changeState("ready");
}

byId("play").onclick = () => show("modes");
byId("helpButton").onclick = () => show("help");
document.querySelectorAll(".back").forEach(button => button.onclick = () => show("menu"));
document.querySelectorAll("[data-mode]").forEach(button => {
    button.onclick = () => start(modes[button.dataset.mode]);
});
byId("start").onclick = () => changeState("playing");
byId("pause").onclick = () => changeState(state === "paused" ? "playing" : "paused");
byId("menuButton").onclick = () => changeState("menu");
byId("restart").onclick = () => start(match.mode);
byId("next").onclick = () => {
    match.startRound();
    changeState("ready");
};

function keyCode(event) {
    const letter = event.key?.toUpperCase();
    if (letter === "A" || letter === "D" || letter === "S") return "Key" + letter;
    if (keys[event.code] || event.code === "KeyP" || event.code === "Escape") {
        return event.code;
    }
    // Older keyboards and embedded browsers can omit both key and code.
    const legacy = { 65: "KeyA", 68: "KeyD", 83: "KeyS" };
    if (legacy[event.keyCode]) return legacy[event.keyCode];
    if (/^[a-z]$/i.test(event.key)) return "Key" + event.key.toUpperCase();
    return event.key;
}

window.addEventListener("keydown", event => {
    if (!match || event.ctrlKey || event.altKey || event.metaKey) return;
    const code = keyCode(event);
    if (code === "Escape") {
        changeState("menu");
    } else if (code === "KeyP" && !event.repeat && !byId("pause").hidden) {
        byId("pause").click();
    } else if (state === "playing" && keys[code]) {
        event.preventDefault();
        if (event.repeat && held.has(code)) return;
        const [index, action] = keys[code];
        if (movementButtons[code]) {
            moveFirstPlayer(code);
        } else if (!event.repeat) {
            commands.push([index, action]);
        }
        if (["left", "right", "down"].includes(action)) {
            held.set(code, { index, action, remaining: 150 });
        }
    }
}, true);
window.addEventListener("keyup", event => held.delete(keyCode(event)));
window.addEventListener("blur", () => {
    if (state === "playing") changeState("paused");
});
