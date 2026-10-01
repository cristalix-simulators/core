package dev.matswuuu.simulator.requirement.listener;

import dev.matswuuu.simulator.requirement.config.BuyShopProductRequirement;
import dev.matswuuu.simulator.requirement.config.world.GoToPointRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.RequirementContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AbstractRequirementListenerTest {

    static class TestContextA implements RequirementContext {
        @Override
        public SimulatorPlayer getSimulatorPlayer() {
            return null;
        }
    }

    static class TestContextB implements RequirementContext {
        @Override
        public SimulatorPlayer getSimulatorPlayer() {
            return null;
        }
    }

    record ProgressCall(RequirementContext context, Requirement requirement, BigNumber count) {
    }

    // Delegate.supports() resolves the context type through the FIRST parameterized interface of the
    // runtime class, so a single generic RecordingDelegate<C> would erase down to a type variable and
    // blow up GenericUtils.getTypeArguments. Every delegate therefore has to name its context type in
    // `implements Delegate<ConcreteContext>` directly, which is what the thin subclasses below do.
    abstract static class RecordingDelegate<C extends RequirementContext> {

        private final Collection<Requirement> requirements;
        private final List<ProgressCall> calls = new ArrayList<>();
        private int requirementsLookups;

        protected RecordingDelegate(Collection<Requirement> requirements) {
            this.requirements = requirements;
        }

        List<ProgressCall> calls() {
            return calls;
        }

        int requirementsLookups() {
            return requirementsLookups;
        }

        Collection<Requirement> requirements() {
            requirementsLookups++;
            return requirements;
        }

        void record(RequirementContext context, Requirement requirement, BigNumber count) {
            calls.add(new ProgressCall(context, requirement, count));
        }
    }

    static class RecordingDelegateA extends RecordingDelegate<TestContextA>
            implements AbstractRequirementListener.Delegate<TestContextA> {

        RecordingDelegateA(Collection<Requirement> requirements) {
            super(requirements);
        }

        @Override
        public Collection<Requirement> getRequirements(TestContextA context) {
            return requirements();
        }

        @Override
        public void addProgress(TestContextA context, Requirement requirement, BigNumber count) {
            record(context, requirement, count);
        }
    }

    static class RecordingDelegateB extends RecordingDelegate<TestContextB>
            implements AbstractRequirementListener.Delegate<TestContextB> {

        RecordingDelegateB(Collection<Requirement> requirements) {
            super(requirements);
        }

        @Override
        public Collection<Requirement> getRequirements(TestContextB context) {
            return requirements();
        }

        @Override
        public void addProgress(TestContextB context, Requirement requirement, BigNumber count) {
            record(context, requirement, count);
        }
    }

    // Same shape as the real GuideShopRequirementListener: match on shop plus product, count from the
    // listener context, and let AbstractRequirementListener drive the iteration and delegation.
    static class StubListener extends AbstractRequirementListener<RequirementContext> {

        @Override
        protected boolean supports(Requirement requirement, Context context) {
            String shopName = context.getData(BuyShopProductRequirement.SHOP_NAME);
            String productId = context.getData(BuyShopProductRequirement.PRODUCT_ID);
            return requirement instanceof BuyShopProductRequirement shopRequirement
                    && shopRequirement.getShopName().equals(shopName)
                    && shopRequirement.getProductId().equals(productId);
        }

        @Override
        protected BigNumber getCount(Context context) {
            return context.getData(BuyShopProductRequirement.QUANTITY);
        }
    }

    private static RequirementListener.Context listenerContext(String shopName,
                                                               String productId,
                                                               BigNumber quantity) {
        Map<String, Object> data = new HashMap<>();
        data.put(BuyShopProductRequirement.SHOP_NAME, shopName);
        data.put(BuyShopProductRequirement.PRODUCT_ID, productId);
        if (quantity != null) {
            data.put(BuyShopProductRequirement.QUANTITY, quantity);
        }
        return new RequirementListener.Context(data);
    }

    private static Requirement shopRequirement(String id, String shopName, String productId) {
        BuyShopProductRequirement requirement = new BuyShopProductRequirement();
        requirement.setId(id);
        requirement.setShopName(shopName);
        requirement.setProductId(productId);
        return requirement;
    }

    private static List<String> progressIds(RecordingDelegate<?> delegate) {
        return delegate.calls().stream()
                .map(call -> call.requirement().getId())
                .toList();
    }

    @Test
    @DisplayName("listener supports a context its delegate accepts")
    void listenerSupportsContextWithMatchingDelegate() {
        // given
        StubListener listener = new StubListener();
        listener.addDelegate(new RecordingDelegateA(List.of()));

        // when / then
        assertTrue(listener.supports(new TestContextA()));
    }

    @Test
    @DisplayName("listener without a matching delegate silently never fires")
    void listenerWithoutMatchingDelegateDoesNotSupportContext() {
        // given
        StubListener otherContextOnly = new StubListener();
        otherContextOnly.addDelegate(new RecordingDelegateB(List.of()));
        StubListener noDelegates = new StubListener();

        // when / then
        assertFalse(otherContextOnly.supports(new TestContextA()));
        assertFalse(noDelegates.supports(new TestContextA()));
        assertFalse(noDelegates.supports(new TestContextB()));
    }

    @Test
    @DisplayName("on completed adds progress to every matching requirement")
    void onCompletedAddsProgressToEveryMatchingRequirement() {
        // given
        Requirement first = shopRequirement("first", "blacksmith", "sword");
        Requirement second = shopRequirement("second", "blacksmith", "sword");
        RecordingDelegateA delegate = new RecordingDelegateA(List.of(first, second));
        StubListener listener = new StubListener();
        listener.addDelegate(delegate);

        // when
        listener.onCompleted(new TestContextA(), BuyShopProductRequirement.class,
                listenerContext("blacksmith", "sword", new BigNumber(3)));

        // then
        assertEquals(List.of("first", "second"), progressIds(delegate));
    }

    @Test
    @DisplayName("on completed skips a matching type with another shop or product")
    void onCompletedSkipsNonMatchingRequirement() {
        // given
        Requirement matching = shopRequirement("matching", "blacksmith", "sword");
        Requirement otherProduct = shopRequirement("other-product", "blacksmith", "shield");
        Requirement otherShop = shopRequirement("other-shop", "alchemy", "sword");
        RecordingDelegateA delegate = new RecordingDelegateA(List.of(matching, otherProduct, otherShop));
        StubListener listener = new StubListener();
        listener.addDelegate(delegate);

        // when
        listener.onCompleted(new TestContextA(), BuyShopProductRequirement.class,
                listenerContext("blacksmith", "sword", new BigNumber(1)));

        // then
        assertEquals(List.of("matching"), progressIds(delegate));
    }

    @Test
    @DisplayName("on completed skips a requirement of another type")
    void onCompletedSkipsRequirementOfOtherType() {
        // given
        Requirement matching = shopRequirement("matching", "blacksmith", "sword");
        GoToPointRequirement goToPoint = new GoToPointRequirement();
        goToPoint.setId("go-to-point");
        goToPoint.setPointName("forge");
        RecordingDelegateA delegate = new RecordingDelegateA(List.of(matching, goToPoint));
        StubListener listener = new StubListener();
        listener.addDelegate(delegate);

        // when
        listener.onCompleted(new TestContextA(), BuyShopProductRequirement.class,
                listenerContext("blacksmith", "sword", new BigNumber(1)));

        // then
        assertEquals(List.of("matching"), progressIds(delegate));
    }

    @Test
    @DisplayName("on completed without a count adds no progress and reads no requirements")
    void onCompletedWithoutCountAddsNoProgress() {
        // given
        Requirement matching = shopRequirement("matching", "blacksmith", "sword");
        RecordingDelegateA delegate = new RecordingDelegateA(List.of(matching));
        StubListener listener = new StubListener();
        listener.addDelegate(delegate);

        // when
        listener.onCompleted(new TestContextA(), BuyShopProductRequirement.class,
                listenerContext("blacksmith", "sword", null));

        // then
        assertTrue(delegate.calls().isEmpty());
        assertEquals(0, delegate.requirementsLookups());
    }

    @Test
    @DisplayName("on completed forwards the exact count and arguments to the delegate")
    void onCompletedForwardsExactCountAndArguments() {
        // given
        Requirement matching = shopRequirement("matching", "blacksmith", "sword");
        RecordingDelegateA delegate = new RecordingDelegateA(List.of(matching));
        StubListener listener = new StubListener();
        listener.addDelegate(delegate);
        BigNumber quantity = new BigNumber(7);
        TestContextA context = new TestContextA();

        // when
        listener.onCompleted(context, BuyShopProductRequirement.class,
                listenerContext("blacksmith", "sword", quantity));

        // then
        assertEquals(1, delegate.calls().size());
        ProgressCall call = delegate.calls().get(0);
        assertSame(context, call.context());
        assertSame(matching, call.requirement());
        assertSame(quantity, call.count());
        assertEquals(7.0, call.count().toDouble());
    }

    @Test
    @DisplayName("on completed uses only the delegate matching the context")
    void onCompletedUsesOnlyDelegateMatchingContext() {
        // given
        Requirement forA = shopRequirement("a", "blacksmith", "sword");
        Requirement forB = shopRequirement("b", "blacksmith", "sword");
        RecordingDelegateA delegateA = new RecordingDelegateA(List.of(forA));
        RecordingDelegateB delegateB = new RecordingDelegateB(List.of(forB));
        StubListener listener = new StubListener();
        listener.addDelegate(delegateA);
        listener.addDelegate(delegateB);

        // when
        listener.onCompleted(new TestContextB(), BuyShopProductRequirement.class,
                listenerContext("blacksmith", "sword", new BigNumber(2)));

        // then
        assertTrue(delegateA.calls().isEmpty());
        assertEquals(0, delegateA.requirementsLookups());
        assertEquals(List.of("b"), progressIds(delegateB));
        assertTrue(listener.supports(new TestContextA()));
        assertTrue(listener.supports(new TestContextB()));
    }

    @Test
    @DisplayName("on completed throws when no delegate supports the context")
    void onCompletedThrowsWhenNoDelegateSupportsContext() {
        // given
        RecordingDelegateA delegate = new RecordingDelegateA(List.of(shopRequirement("a", "blacksmith", "sword")));
        StubListener listener = new StubListener();
        listener.addDelegate(delegate);
        RequirementListener.Context listenerContext =
                listenerContext("blacksmith", "sword", new BigNumber(1));

        // when / then
        assertFalse(listener.supports(new TestContextB()));
        assertThrows(NoSuchElementException.class, () -> listener.onCompleted(
                new TestContextB(), BuyShopProductRequirement.class, listenerContext));
        assertTrue(delegate.calls().isEmpty());
    }
}
