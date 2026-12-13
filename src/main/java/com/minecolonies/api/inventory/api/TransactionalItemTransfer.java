package com.minecolonies.api.inventory.api;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * NeoForge 26.3 inventory operations for migrating legacy colony logistics.
 * Transactions must be shared across extraction and insertion; otherwise a
 * partial destination insertion can lose items or duplicate them.
 */
public final class TransactionalItemTransfer
{
    private TransactionalItemTransfer() {}

    public static ItemStack getStack(ResourceHandler<ItemResource> handler, int slot)
    {
        final ItemResource resource = handler.getResource(slot);
        final int count = handler.getAmountAsInt(slot);
        return resource.isEmpty() || count == 0 ? ItemStack.EMPTY : resource.toStack(count);
    }

    /**
     * Move at most requested items from one slot into another slot. A partial
     * insertion rolls back the first attempt before retrying the smaller amount.
     * The caller owns the parent transaction and may roll back the entire move.
     */
    public static int move(ResourceHandler<ItemResource> source, int sourceSlot,
        ResourceHandler<ItemResource> destination, int destinationSlot, int requested,
        TransactionContext parent)
    {
        if (requested <= 0 || (source == destination && sourceSlot == destinationSlot)) return 0;
        final ItemResource resource = source.getResource(sourceSlot);
        if (resource.isEmpty()) return 0;
        int amount = Math.min(requested, source.getAmountAsInt(sourceSlot));
        while (amount > 0)
        {
            try (Transaction attempt = Transaction.open(parent))
            {
                final int extracted = source.extract(sourceSlot, resource, amount, attempt);
                if (extracted <= 0) return 0;
                final int inserted = destination.insert(destinationSlot, resource, extracted, attempt);
                if (inserted == extracted)
                {
                    attempt.commit();
                    return inserted;
                }
                // The uncommitted attempt rolls back BOTH handlers.
                amount = inserted;
            }
        }
        return 0;
    }

    public static int move(ResourceHandler<ItemResource> source, int sourceSlot,
        ResourceHandler<ItemResource> destination, int destinationSlot, int requested, boolean simulate)
    {
        try (Transaction tx = Transaction.openRoot())
        {
            final int moved = move(source, sourceSlot, destination, destinationSlot, requested, tx);
            if (!simulate) tx.commit();
            return moved;
        }
    }
}
