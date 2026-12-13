package planner.domain.iterator;

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.function.Predicate;

/** Wraps another iterator and returns only the elements that pass the filter. */
public final class FilteringIterator<T> implements Iterator<T> {

    private final Iterator<? extends T> source;
    private final Predicate<? super T> filter;
    private T next;
    private boolean ready;

    public FilteringIterator(Iterator<? extends T> source, Predicate<? super T> filter) {
        this.source = Objects.requireNonNull(source, "source");
        this.filter = Objects.requireNonNull(filter, "filter");
    }

    @Override
    public boolean hasNext() {
        while (!ready && source.hasNext()) {
            T candidate = source.next();
            if (filter.test(candidate)) {
                next = candidate;
                ready = true;
            }
        }
        return ready;
    }

    @Override
    public T next() {
        if (!hasNext()) {
            throw new NoSuchElementException();
        }
        ready = false;
        T element = next;
        next = null;
        return element;
    }
}
