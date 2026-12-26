import { GameMode, world } from "@minecraft/server";
import { square } from "./geometry.js";

// The after-break event omits the hit face. The last plane the view ray
// entered on its way into the original block determines the mining axis.
function hitAxis(player, origin) {
    const eye = player.getHeadLocation();
    const view = player.getViewDirection();
    let entry = -Infinity;
    let axis;
    for (const key of ["x", "y", "z"]) {
        if (view[key] === 0) continue;
        const plane = origin[key] + (view[key] < 0 ? 1 : 0);
        const distance = (plane - eye[key]) / view[key];
        if (distance > entry) {
            entry = distance;
            axis = key;
        }
    }
    return axis;
}

export function mine(event) {
    if (event.itemStackBeforeBreak?.typeId !== "hammer:hammer") return;
    const { player, block, dimension, brokenBlockPermutation } = event;
    if (player.isSneaking || player.getGameMode() !== GameMode.Creative) return;
    if (brokenBlockPermutation.type.id !== "minecraft:stone") return;

    const origin = block.location;
    const axis = hitAxis(player, origin);
    if (!axis) return;
    square(Number(axis === "x"), Number(axis === "y"), (x, y, z) => {
        if (x === 0 && y === 0 && z === 0) return;
        const target = { x: origin.x + x, y: origin.y + y, z: origin.z + z };
        if (target.y < dimension.heightRange.min || target.y >= dimension.heightRange.max) return;
        const neighbor = dimension.getBlock(target);
        if (neighbor?.typeId === "minecraft:stone") neighbor.setType("minecraft:air");
    });
}

world.afterEvents.playerBreakBlock.subscribe(mine);
console.warn("[Hammer] 3x3 mining ready");
