package cn.lunadeer.dominion.uis.chest;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuiltinAreaSubTest {
    @Test
    void childDominionAvailabilityRespectsDepthLimitAndExistingChildren() {
        assertTrue(BuiltinDominionMenu.canHaveChildDominions(false, 0, 1));
        assertFalse(BuiltinDominionMenu.canHaveChildDominions(false, 1, 1));
        assertTrue(BuiltinDominionMenu.canHaveChildDominions(true, 1, 1));
        assertFalse(BuiltinDominionMenu.canHaveChildDominions(false, 0, 0));
        assertTrue(BuiltinDominionMenu.canHaveChildDominions(false, 3, -1));
        assertTrue(BuiltinDominionMenu.canHaveChildDominions(false, 1, 2));
        assertFalse(BuiltinDominionMenu.canHaveChildDominions(false, 2, 2));
    }
}
