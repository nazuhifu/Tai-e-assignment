/*
 * Tai-e: A Static Analysis Framework for Java
 *
 * Copyright (C) 2022 Tian Tan <tiantan@nju.edu.cn>
 * Copyright (C) 2022 Yue Li <yueli@nju.edu.cn>
 *
 * This file is part of Tai-e.
 *
 * Tai-e is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License
 * as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version.
 *
 * Tai-e is distributed in the hope that it will be useful,but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU Lesser General
 * Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with Tai-e. If not, see <https://www.gnu.org/licenses/>.
 */

package pascal.taie.analysis.dataflow.analysis;

import pascal.taie.analysis.dataflow.fact.SetFact;
import pascal.taie.analysis.graph.cfg.CFG;
import pascal.taie.config.AnalysisConfig;
import pascal.taie.ir.exp.LValue;
import pascal.taie.ir.exp.RValue;
import pascal.taie.ir.exp.Var;
import pascal.taie.ir.stmt.Stmt;

/**
 * Implementation of classic live variable analysis.
 */
public class LiveVariableAnalysis extends
        AbstractDataflowAnalysis<Stmt, SetFact<Var>> {

    public static final String ID = "livevar";

    public LiveVariableAnalysis(AnalysisConfig config) {
        super(config);
    }

    @Override
    public boolean isForward() {
        return false;
    }

    @Override
    public SetFact<Var> newBoundaryFact(CFG<Stmt> cfg) {
        /*
         * Boundary fact = data-flow fact at the boundary of the CFG
         *
         * For LIVE VARIABLE analysis (a backward analysis)
         * the boundary is the EXIT of the method
         *
         * At method exit, there is no future code,
         * so NO variables are live.
         *
         * Therefore:
         *   OUT[exit] = ∅
         */
        return new SetFact<>();
    }

    @Override
    public SetFact<Var> newInitialFact() {
        /*
         * Initial fact = starting value for IN/OUT of all nodes
         * before the analysis iterates to a fixpoint.
         *
         * Live variable analysis is a MAY analysis,
         * and the meet operator is UNION
         *
         * The identity element for UNION is the empty set.
         *
         * So we start with:
         *   IN[s] = ∅
         *   OUT[s] = ∅
         */
        return new SetFact<>();
    }

    @Override
    public void meetInto(SetFact<Var> fact, SetFact<Var> target) {
        /*
         * Meet operator combines data-flow facts from
         * multiple control-flow paths.
         *
         * For live variables:
         *   a variable is live if it is live on ANY path
         *
         * Therefore, the meet operator is SET UNION.
         *
         * Parameters:
         *   fact   = source fact (e.g., IN of a successor)
         *   target = destination fact (e.g., OUT of current stmt)
         *
         * Effect:
         *   target = target ∪ fact
         */
        target.union(fact);
    }

    @Override
    public boolean transferNode(Stmt stmt, SetFact<Var> in, SetFact<Var> out) {
        /*
         * This method implements the core transfer function:
         *
         *   IN = USE ∪ (OUT − DEF)
         *
         * Meaning:
         *   1. Variables used in this statement must be live BEFORE it
         *   2. Variables defined here are overwritten, so old values die
         *
         * IMPORTANT:
         *   - "out" is already computed by the framework
         *   - We must compute "in" from "out"
         */

        // newIn = OUT
        SetFact<Var> newIn = new SetFact<>();
        newIn.union(out);

        // remove DEF
        if (stmt.getDef().isPresent()) {
            LValue def = stmt.getDef().get();
            if (def instanceof Var) {
                newIn.remove((Var) def);
            }
        }

        // add USE
        for (RValue use : stmt.getUses()) {
            if (use instanceof Var) {
                newIn.add((Var) use);
            }
        }

        // check for change
        if (in.equals(newIn)) {
            return false;
        } else {
            in.set(newIn);
            System.out.println(in);
            return true;
        }
    }
}
