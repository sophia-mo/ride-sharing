import React, { useState, useCallback, useMemo, useRef, useEffect } from 'react';
import {
  Box,
  VStack,
  HStack,
  Text,
  Button,
  SegmentGroup,
} from '@chakra-ui/react';

const AvailabilityGridCanvas = ({ onAvailabilityChange }) => {
  const [timeFormat, setTimeFormat] = useState('24h');
  const [selectedCells, setSelectedCells] = useState(new Set());
  const [isDragging, setIsDragging] = useState(false);
  const [dragStart, setDragStart] = useState(null);
  const [dragEnd, setDragEnd] = useState(null);
  const [isAdding, setIsAdding] = useState(true);

  const canvasRef = useRef(null);
  const containerRef = useRef(null);

  // Theme-aware colors - using CSS custom properties with fallbacks
  const colors = useMemo(() => {
    // Check if we're in dark mode by looking at the document's computed styles
    const isDarkMode = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;

    return {
      background: isDarkMode ? '#1a202c' : '#ffffff',
      border: isDarkMode ? '#4a5568' : '#e2e8f0',
      headerBg: isDarkMode ? '#2d3748' : '#f7fafc',
      timeLabelBg: isDarkMode ? '#2d3748' : '#f7fafc',
      selected: isDarkMode ? '#2f855a' : '#9ae6b4',
      previewAdd: isDarkMode ? '#276749' : '#c6f6d5',
      previewRemove: isDarkMode ? '#9b2c2c' : '#fed7d7',
      text: isDarkMode ? '#f7fafc' : '#1a202c',
      textMuted: isDarkMode ? '#a0aec0' : '#718096'
    };
  }, []);

  // Grid configuration
  const TIME_LABEL_WIDTH = 60;
  const HEADER_HEIGHT = 30;
  const DAYS_COUNT = 7;
  const CELL_HEIGHT = 10; // Increased from 5px to 10px

  // Make grid width adaptive to parent container
  const [containerWidth, setContainerWidth] = useState(500); // Start with reasonable default
  const CELL_WIDTH = containerWidth > TIME_LABEL_WIDTH ? Math.floor((containerWidth - TIME_LABEL_WIDTH) / DAYS_COUNT) : 70;

  const daysOfWeek = useMemo(() =>
    ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'],
    []
  );

  // Generate time slots - 0:00 to 23:45 (24 hours)
  const timeSlots = useMemo(() => {
    const slots = [];
    for (let hour = 0; hour < 24; hour++) {
      for (let minute = 0; minute < 60; minute += 15) {
        const time24 = `${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}`;

        let time12;
        let showLabel = minute === 0; // Only show labels for :00 times

        if (timeFormat === '12h') {
          const hour12 = hour === 0 ? 12 : hour > 12 ? hour - 12 : hour;
          const ampm = hour < 12 ? 'AM' : 'PM';
          time12 = `${hour12}:${minute.toString().padStart(2, '0')} ${ampm}`;
        }

        slots.push({
          time24,
          time12,
          display: timeFormat === '12h' ? time12 : time24,
          showLabel // Only show label for :00 times
        });
      }
    }
    return slots;
  }, [timeFormat]);

  const canvasWidth = TIME_LABEL_WIDTH + (DAYS_COUNT * CELL_WIDTH);
  const canvasHeight = HEADER_HEIGHT + (timeSlots.length * CELL_HEIGHT);

  const getCellId = useCallback((dayIndex, timeIndex) => `${dayIndex}-${timeIndex}`, []);

  // Calculate rectangle selection area
  const getRectangleSelection = useCallback((start, end) => {
    if (!start || !end) return new Set();

    const minDay = Math.min(start.dayIndex, end.dayIndex);
    const maxDay = Math.max(start.dayIndex, end.dayIndex);
    const minTime = Math.min(start.timeIndex, end.timeIndex);
    const maxTime = Math.max(start.timeIndex, end.timeIndex);

    const cells = new Set();
    for (let day = minDay; day <= maxDay; day++) {
      for (let time = minTime; time <= maxTime; time++) {
        cells.add(getCellId(day, time));
      }
    }
    return cells;
  }, [getCellId]);

  // Get preview cells during drag
  const previewCells = useMemo(() => {
    if (!isDragging || !dragStart) return new Set();
    const endPosition = dragEnd || dragStart;
    return getRectangleSelection(dragStart, endPosition);
  }, [isDragging, dragStart, dragEnd, getRectangleSelection]);

  // Convert mouse position to grid coordinates
  const getGridPosition = useCallback((mouseX, mouseY) => {
    const canvas = canvasRef.current;
    if (!canvas) return null;

    const rect = canvas.getBoundingClientRect();
    const x = mouseX - rect.left;
    const y = mouseY - rect.top;

    // Check if click is in the grid area (not header or time labels)
    if (x < TIME_LABEL_WIDTH || y < HEADER_HEIGHT) return null;

    const dayIndex = Math.floor((x - TIME_LABEL_WIDTH) / CELL_WIDTH);
    const timeIndex = Math.floor((y - HEADER_HEIGHT) / CELL_HEIGHT);

    if (dayIndex < 0 || dayIndex >= DAYS_COUNT || timeIndex < 0 || timeIndex >= timeSlots.length) {
      return null;
    }

    return { dayIndex, timeIndex };
  }, [timeSlots.length, CELL_WIDTH, CELL_HEIGHT]);

  // Draw the entire grid
  const drawGrid = useCallback(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;

    const ctx = canvas.getContext('2d');
    const devicePixelRatio = window.devicePixelRatio || 1;

    // Clear canvas
    ctx.clearRect(0, 0, canvas.width, canvas.height);

    // Draw background
    ctx.fillStyle = colors.background;
    ctx.fillRect(0, 0, canvas.width, canvas.height);

    // Draw header background
    ctx.fillStyle = colors.headerBg;
    ctx.fillRect(0, 0, canvas.width, HEADER_HEIGHT);

    // Draw time label column background
    ctx.fillStyle = colors.timeLabelBg;
    ctx.fillRect(0, 0, TIME_LABEL_WIDTH, canvas.height);

    // Draw grid lines and cells
    ctx.strokeStyle = colors.border;
    ctx.lineWidth = 1;

    // Draw vertical lines
    for (let i = 0; i <= DAYS_COUNT; i++) {
      const x = TIME_LABEL_WIDTH + (i * CELL_WIDTH) + 0.5;
      ctx.beginPath();
      ctx.moveTo(x, 0);
      ctx.lineTo(x, canvas.height);
      ctx.stroke();
    }

    // Draw horizontal lines with different styles
    for (let i = 0; i <= timeSlots.length + 1; i++) {
      const y = (i === 0 ? 0 : HEADER_HEIGHT + ((i - 1) * CELL_HEIGHT)) + 0.5;

      if (i === 0 || i === timeSlots.length + 1) {
        // Draw solid border lines (top and bottom)
        ctx.strokeStyle = colors.border;
        ctx.setLineDash([]);
        ctx.lineWidth = 1;
        ctx.beginPath();
        ctx.moveTo(0, y);
        ctx.lineTo(canvas.width, y);
        ctx.stroke();
      } else {
        // Check what time increment this is
        const timeIndex = i - 1;
        const timeSlot = timeSlots[timeIndex];
        const [hours, minutes] = timeSlot.time24.split(':').map(Number);

        if (minutes === 0) {
          // Hour boundaries - solid line
          ctx.strokeStyle = colors.border;
          ctx.setLineDash([]);
          ctx.lineWidth = 1;
        } else if (minutes === 30) {
          // 30-minute boundaries - dotted line
          ctx.strokeStyle = colors.border;
          ctx.setLineDash([2, 2]);
          ctx.lineWidth = 1;
        } else {
          // 15 and 45 minute boundaries - no line
          continue;
        }

        ctx.beginPath();
        ctx.moveTo(TIME_LABEL_WIDTH, y);
        ctx.lineTo(canvas.width, y);
        ctx.stroke();
      }
    }

    // Reset line dash for other drawings
    ctx.setLineDash([]);

    // Draw header text
    ctx.fillStyle = colors.text;
    ctx.font = '14px -apple-system, BlinkMacSystemFont, "Segoe UI", system-ui, sans-serif';
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';

    // Time label
    ctx.textAlign = 'left';
    ctx.fillText('Time', 8, HEADER_HEIGHT / 2);

    // Day labels
    ctx.textAlign = 'center';
    daysOfWeek.forEach((day, index) => {
      const x = TIME_LABEL_WIDTH + (index * CELL_WIDTH) + (CELL_WIDTH / 2);
      ctx.fillText(day.slice(0, 3), x, HEADER_HEIGHT / 2);
    });

    // Draw time labels and cells
    ctx.font = '10px -apple-system, BlinkMacSystemFont, "Segoe UI", system-ui, sans-serif';
    ctx.fillStyle = colors.textMuted;
    ctx.textAlign = 'left';

    timeSlots.forEach((timeSlot, timeIndex) => {
      const y = HEADER_HEIGHT + (timeIndex * CELL_HEIGHT);

      // Draw time label only for :00 times
      if (timeSlot.showLabel) {
        ctx.fillText(timeSlot.display, 4, y + (CELL_HEIGHT / 2));
      }

      // Draw cells
      daysOfWeek.forEach((_, dayIndex) => {
        const cellId = getCellId(dayIndex, timeIndex);
        const isSelected = selectedCells.has(cellId);
        const isPreview = previewCells.has(cellId);

        const x = TIME_LABEL_WIDTH + (dayIndex * CELL_WIDTH);

        // Determine cell color
        let cellColor = 'transparent';
        if (isDragging) {
          if (isPreview) {
            cellColor = isAdding ? colors.previewAdd : colors.previewRemove;
          } else if (isSelected) {
            cellColor = colors.selected;
          }
        } else {
          if (isSelected) {
            cellColor = colors.selected;
          }
        }

        // Fill cell if it has a color
        if (cellColor !== 'transparent') {
          ctx.fillStyle = cellColor;
          ctx.fillRect(x + 1, y + 1, CELL_WIDTH - 2, CELL_HEIGHT - 2);
        }
      });
    });
  }, [selectedCells, previewCells, isDragging, isAdding, daysOfWeek, timeSlots, getCellId, colors]);

  // Mouse event handlers
  const handleMouseDown = useCallback((e) => {
    const position = getGridPosition(e.clientX, e.clientY);
    if (!position) return;

    const cellId = getCellId(position.dayIndex, position.timeIndex);

    setIsDragging(true);
    setDragStart(position);
    setDragEnd(position);
    setIsAdding(!selectedCells.has(cellId));

    e.preventDefault();
  }, [selectedCells, getCellId, getGridPosition]);

  const handleMouseMove = useCallback((e) => {
    if (!isDragging) return;

    const position = getGridPosition(e.clientX, e.clientY);
    if (position) {
      setDragEnd(position);
    }
  }, [isDragging, getGridPosition]);

  const handleMouseUp = useCallback(() => {
    if (!isDragging || !dragStart || !dragEnd) return;

    const rectangleCells = getRectangleSelection(dragStart, dragEnd);
    const newSelected = new Set(selectedCells);

    rectangleCells.forEach(cellId => {
      if (isAdding) {
        newSelected.add(cellId);
      } else {
        newSelected.delete(cellId);
      }
    });

    setSelectedCells(newSelected);
    setIsDragging(false);
    setDragStart(null);
    setDragEnd(null);

    // Convert selected cells to availability format
    const availability = Array.from(newSelected).map(cellId => {
      const [dayIndex, timeIndex] = cellId.split('-').map(Number);
      return {
        day: daysOfWeek[dayIndex],
        time: timeSlots[timeIndex].time24
      };
    });

    if (onAvailabilityChange) {
      onAvailabilityChange(availability);
    }
  }, [isDragging, dragStart, dragEnd, getRectangleSelection, selectedCells, isAdding, daysOfWeek, timeSlots, onAvailabilityChange]);

  const clearAll = useCallback(() => {
    setSelectedCells(new Set());
    if (onAvailabilityChange) {
      onAvailabilityChange([]);
    }
  }, [onAvailabilityChange]);

  const selectAll = useCallback(() => {
    const allCells = new Set();
    daysOfWeek.forEach((_, dayIndex) => {
      timeSlots.forEach((_, timeIndex) => {
        allCells.add(getCellId(dayIndex, timeIndex));
      });
    });
    setSelectedCells(allCells);

    const availability = Array.from(allCells).map(cellId => {
      const [dayIndex, timeIndex] = cellId.split('-').map(Number);
      return {
        day: daysOfWeek[dayIndex],
        time: timeSlots[timeIndex].time24
      };
    });

    if (onAvailabilityChange) {
      onAvailabilityChange(availability);
    }
  }, [daysOfWeek, timeSlots, getCellId, onAvailabilityChange]);

  // Set up container width observer
  useEffect(() => {
    const container = containerRef.current;
    if (!container) return;

    // Set initial width immediately
    setContainerWidth(container.getBoundingClientRect().width);

    const resizeObserver = new ResizeObserver((entries) => {
      for (const entry of entries) {
        setContainerWidth(entry.contentRect.width);
      }
    });

    resizeObserver.observe(container);

    return () => {
      resizeObserver.disconnect();
    };
  }, []);

  // Set up canvas and event listeners
  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;

    // Set up high-DPI canvas
    const devicePixelRatio = window.devicePixelRatio || 1;

    canvas.width = canvasWidth * devicePixelRatio;
    canvas.height = canvasHeight * devicePixelRatio;
    canvas.style.width = `${canvasWidth}px`;
    canvas.style.height = `${canvasHeight}px`;

    const ctx = canvas.getContext('2d');
    ctx.scale(devicePixelRatio, devicePixelRatio);

    // Add global mouse up listener
    const handleGlobalMouseUp = () => {
      if (isDragging) {
        handleMouseUp();
      }
    };

    document.addEventListener('mouseup', handleGlobalMouseUp);
    document.addEventListener('mousemove', handleMouseMove);

    return () => {
      document.removeEventListener('mouseup', handleGlobalMouseUp);
      document.removeEventListener('mousemove', handleMouseMove);
    };
  }, [canvasWidth, canvasHeight, isDragging, handleMouseUp, handleMouseMove, containerWidth]);

  // Redraw canvas when state changes
  useEffect(() => {
    drawGrid();
  }, [drawGrid]);

  return (
    <VStack spacing={4} align="stretch">
      {/* Controls */}
      <HStack justify="space-between" flexWrap="wrap">
        <HStack spacing={4}>
          <Text fontSize="lg" fontWeight="semibold">
            Availability Grid (Canvas)
          </Text>
          <SegmentGroup.Root value={timeFormat} onValueChange={(e) => setTimeFormat(e.value)}>
            <SegmentGroup.Indicator />
            <SegmentGroup.Items items={["24h", "12h"]} />
          </SegmentGroup.Root>
        </HStack>
        <HStack spacing={2}>
          <Button size="sm" variant="outline" onClick={clearAll}>
            Clear All
          </Button>
          <Button size="sm" variant="outline" onClick={selectAll}>
            Select All
          </Button>
        </HStack>
      </HStack>

      {/* Instructions */}
      <Text fontSize="sm" color="gray.600">
        Click and drag to select your available times. Green cells indicate when you're available.
      </Text>

      {/* Canvas Container */}
      <Box
        ref={containerRef}
        overflowX="auto"
        border="1px solid"
        borderColor="border.default"
        borderRadius="md"
        bg="bg.default"
      >
        <canvas
          ref={canvasRef}
          onMouseDown={handleMouseDown}
          style={{
            display: 'block',
            cursor: isDragging ? 'crosshair' : 'pointer'
          }}
        />
      </Box>

      {/* Selection Info */}
      <Text fontSize="sm">
        Selected {selectedCells.size} time slots
      </Text>
    </VStack>
  );
};

export default AvailabilityGridCanvas;