import net.j40climb.hammer.common.item.abilities.multiblock.FlatMining;
import org.teavm.jso.JSExport;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

public final class HammerBridge {
    @JSFunctor
    public interface Visitor extends JSObject {
        void visit(int x, int y, int z);
    }

    @JSExport
    public static void square(int normalX, int normalY, Visitor visitor) {
        FlatMining.forEach(1, normalX, normalY, visitor::visit);
    }
}
