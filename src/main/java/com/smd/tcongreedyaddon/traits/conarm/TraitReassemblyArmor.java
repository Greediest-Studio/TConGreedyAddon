package com.smd.tcongreedyaddon.traits.conarm;

import c4.conarm.lib.traits.AbstractArmorTrait;
import com.smd.tcongreedyaddon.traits.something.TraitConstructTechnologicalReassembly;

public final class TraitReassemblyArmor extends AbstractArmorTrait {
    public static final String ID = TraitConstructTechnologicalReassembly.ID + "_armor";

    public TraitReassemblyArmor() {
        super(TraitConstructTechnologicalReassembly.ID, 0xD2A652);
    }
}
