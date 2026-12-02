package com.vidal1shere.jasper.layer;

public record LayerKey(AnimationTarget target, Layer layer) {
    // An equipment target animates the item it holds, so its plays always end with it; a model play ends with the item when its layer says so
    public boolean endsOnItemChange() {
        return target != AnimationTarget.MODEL || layer.policy().endsOn(EndCondition.ITEM_CHANGE);
    }
}
