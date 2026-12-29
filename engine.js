export const modes = {
    easy: { title: "Easy", delay: 650, attacks: false, faster: true },
    battle: { title: "Battle", delay: 650, attacks: true, faster: false },
    master: { title: "Master Battle", delay: 450, attacks: true, faster: true }
};

const shapes = {
    I: ["....", "####", "....", "...."],
    J: ["#..", "###", "..."],
    L: ["..#", "###", "..."],
    O: ["##", "##"],
    S: [".##", "##.", "..."],
    T: [".#.", "###", "..."],
    Z: ["##.", ".##", "..."]
};

export const pieces = {};
for (const [name, rows] of Object.entries(shapes)) {
    const size = rows.length;
    let cells = [];
    rows.forEach((row, y) => {
        for (let x = 0; x < size; x++) {
            if (row[x] === "#") cells.push([x, y]);
        }
    });
    pieces[name] = [];
    for (let turn = 0; turn < 4; turn++) {
        pieces[name].push(cells);
        cells = cells.map(([x, y]) => [size - 1 - y, x]);
    }
}

function sharedSequence() {
    const order = [];
    return () => {
        let index = 0;
        return () => {
            if (index === order.length) {
                const bag = Object.keys(shapes);
                for (let i = bag.length - 1; i > 0; i--) {
                    const j = Math.floor(Math.random() * (i + 1));
                    [bag[i], bag[j]] = [bag[j], bag[i]];
                }
                order.push(...bag);
            }
            return order[index++];
        };
    };
}

function emptyRow() {
    return Array(10).fill(null);
}

export class Player {
    constructor(mode, draw) {
        this.mode = mode;
        this.draw = draw;
        this.board = Array.from({ length: 20 }, emptyRow);
        this.next = [draw(), draw(), draw()];
        this.held = null;
        this.holdUsed = false;
        this.score = 0;
        this.lines = 0;
        this.combo = 0;
        this.sent = 0;
        this.blocked = 0;
        this.incoming = [];
        this.notice = "";
        this.flash = 0;
        this.spawn(this.takeNext());
    }

    takeNext() {
        this.next.push(this.draw());
        return this.next.shift();
    }

    spawn(name) {
        this.piece = name;
        this.turn = 0;
        this.x = Math.floor((10 - shapes[name].length) / 2);
        this.y = 0;
        this.gravity = 0;
        this.grounded = 0;
        this.locked = false;
        this.attack = 0;
        this.over = !this.fits(this.x, this.y);
    }

    fits(x, y, turn = this.turn) {
        return pieces[this.piece][turn].every(([dx, dy]) =>
            x + dx >= 0 && x + dx < 10 && y + dy >= 0 && y + dy < 20
            && !this.board[y + dy][x + dx]);
    }

    landing() {
        let row = this.y;
        while (this.fits(this.x, row + 1)) row++;
        return row;
    }

    act(action) {
        if (this.over || this.locked) return;
        if (action === "left" || action === "right") {
            const x = this.x + (action === "left" ? -1 : 1);
            if (this.fits(x, this.y)) this.x = x;
        } else if (action === "rotate") {
            const turn = (this.turn + 1) % 4;
            for (const offset of [0, -1, 1, -2, 2]) {
                if (this.fits(this.x + offset, this.y, turn)) {
                    this.x += offset;
                    this.turn = turn;
                    break;
                }
            }
        } else if (action === "down" && this.fits(this.x, this.y + 1)) {
            this.y++;
            this.gravity = 0;
            this.grounded = 0;
        } else if (action === "drop") {
            this.y = this.landing();
            this.lock();
        } else if (action === "hold" && !this.holdUsed) {
            const replacement = this.held || this.takeNext();
            this.held = this.piece;
            this.holdUsed = true;
            this.spawn(replacement);
        }
    }

    advance(ms) {
        this.flash = Math.max(0, this.flash - ms);
        if (this.locked || this.over) return;
        const level = this.mode.faster ? Math.floor(this.lines / 10) : 0;
        const delay = Math.max(100, this.mode.delay - 65 * level);
        this.gravity += ms;
        if (this.gravity >= delay) {
            this.gravity -= delay;
            if (this.fits(this.x, this.y + 1)) this.y++;
        }
        if (this.fits(this.x, this.y + 1)) {
            this.grounded = 0;
        } else {
            this.grounded += ms;
            if (this.grounded >= 350) this.lock();
        }
    }

    lock() {
        for (const [dx, dy] of pieces[this.piece][this.turn]) {
            this.board[this.y + dy][this.x + dx] = this.piece;
        }
        this.board = this.board.filter(row => row.includes(null));
        const cleared = 20 - this.board.length;
        while (this.board.length < 20) this.board.unshift(emptyRow());
        this.lines += cleared;
        this.score += [0, 100, 300, 500, 800][cleared];
        this.combo = cleared ? this.combo + 1 : 0;
        if (this.mode.attacks) {
            this.attack = [0, 0, 1, 2, 4][cleared];
            if (this.mode === modes.master && this.combo >= 2) this.attack++;
        }
        if (cleared) this.announce("+" + cleared + " lines");
        this.locked = true;
    }

    announce(message) {
        this.notice = message;
        this.flash = 1100;
    }

    cancelAttack() {
        const blocked = Math.min(this.attack, this.incoming.length);
        this.incoming.splice(0, blocked);
        this.blocked += blocked;
        this.sent += this.attack - blocked;
        return { sent: this.attack - blocked, blocked };
    }

    finishLock({ sent, blocked }) {
        if (!this.locked) return;
        let received = 0;
        for (const hole of this.incoming) {
            if (this.board[0].some(Boolean)) {
                this.over = true;
                break;
            }
            this.board.shift();
            const row = Array(10).fill("G");
            row[hole] = null;
            this.board.push(row);
            received++;
        }
        this.incoming = [];
        const feedback = [];
        if (sent) feedback.push("Sent +" + sent);
        if (blocked) feedback.push("Blocked " + blocked);
        if (received) feedback.push("Received " + received);
        if (feedback.length) this.announce(feedback.join(" · "));
        this.holdUsed = false;
        if (!this.over) this.spawn(this.takeNext());
    }
}

export class Match {
    constructor(mode) {
        this.mode = mode;
        this.wins = [0, 0];
        this.round = 0;
        this.startRound();
    }

    startRound() {
        const cursor = sharedSequence();
        this.players = [new Player(this.mode, cursor()), new Player(this.mode, cursor())];
        this.round++;
        this.result = null;
    }

    advance(ms) {
        if (this.result !== null) return;
        const [first, second] = this.players;
        first.advance(ms);
        second.advance(ms);
        // Both players cancel earlier attacks before either sends new rows.
        const a = first.cancelAttack();
        const b = second.cancelAttack();
        for (let i = 0; i < a.sent; i++) second.incoming.push(Math.floor(Math.random() * 10));
        for (let i = 0; i < b.sent; i++) first.incoming.push(Math.floor(Math.random() * 10));
        first.finishLock(a);
        second.finishLock(b);
        if (first.over || second.over) {
            this.result = first.over && second.over ? 0 : first.over ? 2 : 1;
            if (this.result) this.wins[this.result - 1]++;
        }
    }

    get finished() {
        return this.result !== null &&
            (this.mode !== modes.master || this.wins.includes(2) || this.round === 3);
    }

    get winner() {
        if (this.mode !== modes.master) return this.result;
        return this.wins.indexOf(2) + 1;
    }
}
