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

package pascal.taie.analysis.dataflow.solver;

import pascal.taie.analysis.dataflow.analysis.DataflowAnalysis;
import pascal.taie.analysis.dataflow.fact.DataflowResult;
import pascal.taie.analysis.graph.cfg.CFG;

class IterativeSolver<Node, Fact> extends Solver<Node, Fact> {

    public IterativeSolver(DataflowAnalysis<Node, Fact> analysis) {
        super(analysis);
    }

    @Override
    protected void doSolveForward(CFG<Node> cfg, DataflowResult<Node, Fact> result) {
        throw new UnsupportedOperationException();
    }

    @Override
    protected void doSolveBackward(CFG<Node> cfg, DataflowResult<Node, Fact> result) {
        /*
         * Indicates whether any data-flow fact was modified in the last iteration.
         * If no modification happens in a full pass, a fixpoint is reached.
         */
        boolean modified = true;

        /*
         * Iterate until the data-flow facts stabilize (fixpoint).
         */
        while (modified) {
            /*
             * Assume no changes in this iteration.
             * If any node updates its IN fact, this will be set to true.
             */
            modified = false;

            /*
             * Traverse all CFG nodes.
             * (Order does not affect correctness, only convergence speed.)
             */
            for (Node node: cfg.getNodes()) {
                /*
                 * Skip the EXIT node.
                 *
                 * Reason:
                 *   IN[exit] is the boundary fact in backward analysis
                 *   and must not be recomputed by the transfer function.
                 */
                if (!cfg.isExit(node)) {
                    /*
                     * Step 1: Compute OUT[node].
                     *
                     * For backward analysis:
                     *   OUT[node] is the meet (e.g., union) of IN facts
                     *   of all successor nodes.
                     */
                    for (Node successor : cfg.getSuccsOf(node)) {
                        analysis.meetInto(
                                result.getInFact(successor),
                                result.getOutFact(node));
                    }
                    /*
                     * Step 2: Apply the transfer function.
                     *
                     * transferNode computes:
                     *   IN[node] = f(node, OUT[node])
                     *
                     * It returns true if IN[node] changes.
                     */
                    modified |= analysis.transferNode(
                            node,
                            result.getInFact(node),
                            result.getOutFact(node));
                }
            }
        }
    }
}
